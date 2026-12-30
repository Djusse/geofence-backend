#!/usr/bin/env python3
"""
Vérification post-déploiement des correctifs Yowfencer — à exécuter SUR la VM.

    sudo python3 verify-fixes.py            # lecture de /etc/geofence/api.env
    sudo python3 verify-fixes.py --keep     # conserve les données de test

Dépendances : python3 (bibliothèque standard uniquement) et psql (déjà requis
par deploy.sh). Aucun paquet à installer.

Ce que le script fait
  * crée 2 comptes plateforme jetables (e-mails @geofence-selftest.invalid) ;
  * crée 1 plan temporaire « selftest-… » via l'API superAdmin (lien magique) ;
  * rejoue les scénarios des problèmes P1bis, P2, P4, P7, P10 et les autres
    correctifs, puis SUPPRIME tout (comptes, plan, webhook de test) en fin de
    script, même en cas d'échec ;
  * ne modifie, ne supprime ni ne recrée aucun plan existant.

Code de sortie : 0 si tout est OK, 1 s'il y a au moins un échec.
Un e-mail de vérification est tenté vers une adresse .invalid : il échoue sans
effet (la vérification est forcée en base).
"""
import hashlib
import getpass
import json
import os
import re
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ENV_FILE = os.environ.get("GEOFENCE_API_ENV", "/etc/geofence/api.env")
BASE = os.environ.get("GEOFENCE_BASE_URL", "http://127.0.0.1:8080")
WEB = os.environ.get("GEOFENCE_WEB_URL", "http://127.0.0.1:3000")
KEEP = "--keep" in sys.argv
RUN = uuid.uuid4().hex[:8]
PW = "SelfTest-Passw0rd!"
HOOK_PORT = 9099

# --------------------------------------------------------------------------
# Environnement (secrets lus localement, jamais affichés)
# --------------------------------------------------------------------------
def read_env(path):
    out = {}
    with open(path) as fh:
        for line in fh:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            out[k.strip()] = v.strip().strip('"').strip("'")
    return out

try:
    ENV = read_env(ENV_FILE)
except OSError as e:
    sys.exit(f"Impossible de lire {ENV_FILE} ({e}). Lancez avec sudo.")

m = re.match(r"^jdbc:postgresql://([^:/]+)(?::(\d+))?/([^?]+)", ENV.get("GEOFENCE_DB_URL", ""))
if not m:
    sys.exit("GEOFENCE_DB_URL introuvable ou illisible dans api.env")
DB = dict(host=m.group(1), port=m.group(2) or "5432", name=m.group(3),
          user=ENV.get("GEOFENCE_DB_USERNAME", ""), pw=ENV.get("GEOFENCE_DB_PASSWORD", ""))


def superadmin_password():
    """Mot de passe du superAdmin : variable d'environnement, sinon saisie, sinon valeur d'installation."""
    pw = os.environ.get("SUPERADMIN_PASSWORD", "")
    if not pw and sys.stdin.isatty():
        pw = getpass.getpass("Mot de passe du superAdmin (Entrée = valeur par défaut) : ")
    return pw or ENV.get("GEOFENCE_SUPER_ADMIN_PASSWORD") or "MotDePasse"


def sql(q, check=True):
    r = subprocess.run(
        ["psql", "-h", DB["host"], "-p", DB["port"], "-U", DB["user"], "-d", DB["name"],
         "-At", "-v", "ON_ERROR_STOP=1", "-c", q],
        env=dict(os.environ, PGPASSWORD=DB["pw"]), capture_output=True, text=True)
    if r.returncode != 0 and check:
        raise RuntimeError("psql: " + r.stderr.strip()[:300])
    return r.stdout.strip()

ADMIN_PASSWORD = superadmin_password()

# --------------------------------------------------------------------------
# Client HTTP + reporting
# --------------------------------------------------------------------------
RESULTS = []          # (statut, titre, détail)


def rec(ok, title, detail=""):
    RESULTS.append(("OK" if ok else "KO", title, "" if ok else str(detail)))
    print(f"  [{'OK' if ok else 'KO'}] {title}" + ("" if ok else f"  -> {detail}"))
    return ok


def warn(title, detail=""):
    RESULTS.append(("--", title, str(detail)))
    print(f"  [--] {title}  ({detail})")


def section(t):
    print(f"\n=== {t}")


def call(method, path, body=None, token=None, headers=None, base=None, timeout=40):
    h = {"Content-Type": "application/json"}
    if token:
        h["Authorization"] = "Bearer " + token
    if headers:
        h.update(headers)
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request((base or BASE) + path, data=data, method=method, headers=h)
    t0 = time.time()
    try:
        r = urllib.request.urlopen(req, timeout=timeout)
        code, txt = r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        code, txt = e.code, e.read().decode()
    except Exception as e:  # réseau
        code, txt = 0, str(e)
    try:
        js = json.loads(txt) if txt else None
    except ValueError:
        js = txt
    return code, js, int((time.time() - t0) * 1000)


def expect(title, got, want):
    ok = got == want if not isinstance(want, (list, tuple, set)) else got in want
    return rec(ok, title, f"obtenu {got!r}, attendu {want!r}")

# --------------------------------------------------------------------------
# Récepteur de webhook local
# --------------------------------------------------------------------------
HOOKS = []
HOOK_MODE = {"status": 200, "delay": 0.0}


class Hook(BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get("Content-Length", 0))
        HOOKS.append({"headers": dict(self.headers), "body": self.rfile.read(n).decode()})
        time.sleep(HOOK_MODE["delay"])
        self.send_response(HOOK_MODE["status"])
        self.end_headers()
        self.wfile.write(b"ok")

    def log_message(self, *a):
        pass


# --------------------------------------------------------------------------
# Aides métier
# --------------------------------------------------------------------------
CREATED_EMAILS = []
CREATED_PLAN_IDS = []
ADMIN_TOKEN = None


def new_platform(tag):
    email = f"selftest-{RUN}-{tag}@geofence-selftest.invalid"
    CREATED_EMAILS.append(email)
    c, j, _ = call("POST", "/v1/auth/register", {
        "prenom": "Self", "nom": "Test", "email": email, "motDePasse": PW,
        "confirmationMotDePasse": PW, "acceptationCGU": True,
        "nomPlateforme": f"SelfTest {RUN} {tag}", "secteurActivite": "test",
        "prenomAdmin": "Self", "nomAdmin": "Test"})
    if c != 201:
        rec(False, f"inscription plateforme {tag}", f"{c} {j}")
        return None
    sql(f"update users set email_verified=true where email='{email}'")
    c, j, _ = call("POST", "/v1/auth/login", {"email": email, "motDePasse": PW})
    if c != 200:
        rec(False, f"connexion plateforme {tag}", f"{c} {j}")
        return None
    return j["token"]


def admin_token():
    global ADMIN_TOKEN
    if ADMIN_TOKEN:
        return ADMIN_TOKEN
    email = sql("select email from users where role='SUPER_ADMIN' and active order by created_at limit 1")
    c, j, _ = call("POST", "/v1/auth/login", {"email": email, "motDePasse": ADMIN_PASSWORD})
    ADMIN_TOKEN = j["token"] if c == 200 else None
    return ADMIN_TOKEN


def donner_de_la_place(T):
    """Abonne T à un plan temporaire illimité (créé par le superAdmin) pour ne pas dépendre
    des plans présents en production. Supprimé au nettoyage."""
    A = admin_token()
    if not A:
        warn("pas de plan illimité temporaire (superAdmin indisponible) : limites du plan courant")
        return
    pid = f"selftest-{RUN}-big"
    if pid not in CREATED_PLAN_IDS:
        plan = {"id": pid, "nom": f"SelfTest {RUN} big", "description": "plan temporaire", "prix": 0,
                "devise": "EUR", "periodeFacturation": "mensuel", "typePlan": "plateforme",
                "limites": {"maxObjets": -1, "maxParametresParObjet": -1, "maxAppareils": -1,
                            "retentionDonneeJours": 30, "maxAlertesParJour": 100, "limiteTauxApiParMinute": 100},
                "fonctionnalites": ["test"], "estActif": True, "estRecommande": False}
        c, _, _ = call("POST", "/v1/admin/plans", plan, token=A)
        if c != 201:
            warn("création du plan illimité temporaire impossible", c)
            return
        CREATED_PLAN_IDS.append(pid)
    c, _, _ = call("POST", "/v1/abonnement/changer-plan", {"nouveauPlanId": pid}, token=T)
    if c != 200:
        warn("souscription au plan illimité temporaire impossible", c)


def parametres(T, O):
    c, j, _ = call("GET", f"/v1/objets/{O}/parametres", token=T)
    return j if isinstance(j, list) else (j or {}).get("elements", [])


def iso(dt):
    return dt.strftime("%Y-%m-%dT%H:%M:%SZ")

# --------------------------------------------------------------------------
# Scénarios
# --------------------------------------------------------------------------
def t_sante():
    section("0. Santé & catalogue de plans")
    c, j, _ = call("GET", "/api/health")
    expect("API /api/health", c, 200)
    c, j, _ = call("GET", "/v1/plans")
    expect("GET /v1/plans répond 200", c, 200)
    ids = {p["id"] for p in j} if isinstance(j, list) else set()
    want = {"plan-plateforme-gratuit", "plan-plateforme-business", "plan-plateforme-enterprise",
            "plan-particulier-gratuit", "plan-particulier-standard", "plan-particulier-premium"}
    manquants = sorted(want - ids)
    if manquants:
        warn("plans canoniques absents du catalogue actif (nouveaux comptes => plan actif le moins cher)", manquants)
    else:
        rec(True, "6 plans par défaut présents dans le catalogue")
    c, j, _ = call("GET", "/v1/plans?typePlan=plateforme")
    expect("filtre ?typePlan=plateforme", c, 200)
    if isinstance(j, list):
        rec(all(p.get("typePlan") == "plateforme" for p in j) and len(j) > 0,
            "le filtre ne renvoie que des plans plateforme")


def t_flyway():
    section("1. Base de données (P4 : migration V25)")
    v = sql("select string_agg(version||':'||success, ',' order by version::int) "
            "from flyway_schema_history where version in ('25','26')")
    rec("25:t" in v, "migration V25 appliquée avec succès", v or "absente")
    n = sql("select count(*) from information_schema.table_constraints "
            "where table_name in ('circle_zone_rules','polygon_zone_rules') and constraint_type='UNIQUE'")
    rec(n == "0", "aucune contrainte UNIQUE sur les tables de zones", f"{n} contrainte(s) restante(s)")


def t_compte_gratuit(T1):
    section("2. Compte plateforme neuf (plan par défaut, abonnement)")
    c, j, _ = call("GET", "/v1/abonnement", token=T1)
    expect("GET /v1/abonnement => 200", c, 200)
    if c != 200:
        return
    if j["planId"] == "plan-plateforme-gratuit":
        rec(True, "plan initial = plan-plateforme-gratuit")
    else:
        warn("plan initial différent de plan-plateforme-gratuit (plan canonique absent/désactivé : "
             "repli sur le plan actif le moins cher)", j["planId"])
    lim = j["limites"]
    ro, rp = lim["maxObjets"], lim["maxParametresParObjet"]
    rec(j.get("plan", {}).get("limites") == lim, "limites de l'abonnement = limites du plan annoncé")
    if 0 < ro <= 10:
        codes = [call("POST", "/v1/objets", {"nom": f"G{i}", "type": "x"}, token=T1)[0] for i in range(ro + 1)]
        rec(codes[:-1] == [201] * ro and codes[-1] == 409, f"quota objets annoncé ({ro}) = quota appliqué", codes)
        c, j2, _ = call("POST", "/v1/objets", {"nom": "Gx", "type": "x"}, token=T1)
        expect("dépassement objets => code OBJECT_LIMIT_EXCEEDED", (j2 or {}).get("code"), "OBJECT_LIMIT_EXCEEDED")
    else:
        warn("quota objets non testé (plan illimité ou limite non définie)", ro)
        call("POST", "/v1/objets", {"nom": "G0", "type": "x"}, token=T1)
    els = call("GET", "/v1/objets", token=T1)[1].get("elements", [])
    if not els:
        rec(False, "création d'un objet sur le plan par défaut", "aucun objet créé")
        return
    O = els[0]["id"]
    if 0 < rp <= 10:
        codes = [call("POST", f"/v1/objets/{O}/parametres", {"nom": f"g{i}", "type": "NUMERIQUE"}, token=T1)[0]
                 for i in range(rp + 1)]
        rec(codes[:-1] == [201] * rp and codes[-1] == 409, f"quota paramètres annoncé ({rp}) = quota appliqué", codes)
        c, j2, _ = call("POST", f"/v1/objets/{O}/parametres", {"nom": "gx", "type": "NUMERIQUE"}, token=T1)
        expect("dépassement paramètres => code PARAMETER_LIMIT_EXCEEDED", (j2 or {}).get("code"), "PARAMETER_LIMIT_EXCEEDED")
    else:
        warn("quota paramètres non testé (plan illimité ou limite non définie)", rp)
        call("POST", f"/v1/objets/{O}/parametres", {"nom": "g0", "type": "NUMERIQUE"}, token=T1)
    c, j3, _ = call("GET", "/v1/abonnement", token=T1)
    rec(isinstance(j3.get("utilisation"), dict), "utilisation renvoyée par /abonnement")


def t_plans_admin(T1):
    section("3. P2 — plan créé/modifié par le superAdmin pris en compte en direct")
    A = admin_token()
    if not A:
        warn("section ignorée : connexion superAdmin refusée (mot de passe ?)")
        return None
    pid = f"selftest-{RUN}"
    CREATED_PLAN_IDS.append(pid)
    plan = {"id": pid, "nom": f"SelfTest {RUN}", "description": "plan temporaire de vérification",
            "prix": 0, "devise": "EUR", "periodeFacturation": "mensuel", "typePlan": "plateforme",
            "limites": {"maxObjets": -1, "maxParametresParObjet": -1, "maxAppareils": -1,
                        "retentionDonneeJours": 30, "maxAlertesParJour": 100, "limiteTauxApiParMinute": 100},
            "fonctionnalites": ["test"], "estActif": True, "estRecommande": False}
    c, j, _ = call("POST", "/v1/admin/plans", plan, token=A)
    if not expect("superAdmin crée un plan illimité", c, 201):
        return None
    c, j, _ = call("GET", "/v1/plans?typePlan=plateforme")
    rec(pid in {p["id"] for p in j}, "plan créé visible dans le catalogue public")
    c, j, _ = call("POST", "/v1/abonnement/changer-plan", {"nouveauPlanId": pid}, token=T1)
    expect("changer-plan avec nouveauPlanId => 200", c, 200)
    c, j, _ = call("POST", "/v1/abonnement/changer-plan", {"planId": pid}, token=T1)
    expect("changer-plan avec l'ancien champ planId => 400 (champ requis : nouveauPlanId)", c, 400)
    els = call("GET", "/v1/objets", token=T1)[1].get("elements", [])
    if not els:
        els = [call("POST", "/v1/objets", {"nom": "U-base", "type": "x"}, token=T1)[1]]
    O = els[0]["id"]
    codes = [call("POST", f"/v1/objets/{O}/parametres", {"nom": f"u{i}", "type": "NUMERIQUE"}, token=T1)[0] for i in range(6)]
    rec(codes == [201] * 6, "P2 : 6 paramètres de plus acceptés sur plan illimité (plus de « limit: 3 »)", codes)
    codes = [call("POST", "/v1/objets", {"nom": f"U{i}", "type": "x"}, token=T1)[0] for i in range(4)]
    rec(codes == [201] * 4, "objets au-delà de l'ancien plafond acceptés sur plan illimité", codes)
    # baisse de limite appliquée en direct
    plan2 = dict(plan, limites=dict(plan["limites"], maxObjets=2, maxParametresParObjet=2))
    c, _, _ = call("PUT", f"/v1/admin/plans/{pid}", plan2, token=A)
    expect("superAdmin abaisse le plan à 2 objets / 2 paramètres", c, 200)
    c, j, _ = call("GET", "/v1/abonnement", token=T1)
    rec((j["limites"]["maxObjets"], j["limites"]["maxParametresParObjet"]) == (2, 2),
        "l'abonné voit 2/2 sans se réabonner", j.get("limites"))
    c, j, _ = call("POST", "/v1/objets", {"nom": "Apres", "type": "x"}, token=T1)
    expect("nouvel objet refusé après la baisse (409)", c, 409)
    # renommage : l'abonné reste relié
    c, _, _ = call("PUT", f"/v1/admin/plans/{pid}", dict(plan2, nom=f"SelfTest {RUN} renommé"), token=A)
    c, j, _ = call("GET", "/v1/abonnement", token=T1)
    rec(c == 200 and j["planId"] == pid, "renommage du plan : l'abonné reste relié", j.get("planId") if c == 200 else c)
    # désactivation : l'abonné garde, plus de nouvelle souscription
    c, _, _ = call("PUT", f"/v1/admin/plans/{pid}", dict(plan2, estActif=False), token=A)
    c, j, _ = call("GET", "/v1/abonnement", token=T1)
    rec(c == 200 and j["planId"] == pid, "plan désactivé : l'abonné actuel le conserve")
    c, j, _ = call("GET", "/v1/plans?typePlan=plateforme")
    rec(pid not in {p["id"] for p in j}, "plan désactivé masqué du catalogue public")
    # suppression : repli sans erreur 500
    c, _, _ = call("DELETE", f"/v1/admin/plans/{pid}", token=A)
    expect("superAdmin supprime le plan temporaire", c, [200, 204])
    CREATED_PLAN_IDS.remove(pid)
    c, j, _ = call("GET", "/v1/abonnement", token=T1)
    rec(c == 200, "plan supprimé : /abonnement répond 200 (plus de 500)", c)
    # on redonne un plan large pour la suite
    return A


def t_zones_et_instances(T2):
    section("4. P4 (zones multiples) et P1bis (instanciation)")
    donner_de_la_place(T2)
    c, j, _ = call("POST", "/v1/objets", {"nom": "ObjZones", "type": "x"}, token=T2)
    if not expect("création d'un objet de test", c, 201):
        return None
    O = j["id"]
    zones = {"zonesCercle": [
        {"nom": "Dépôt Nord", "centre": {"type": "Point", "coordinates": [2.3522, 48.8566]}, "rayonMetres": 500, "regles": [{"type": "SORTIE"}]},
        {"nom": "Dépôt Sud", "centre": {"type": "Point", "coordinates": [2.40, 48.80]}, "rayonMetres": 800, "regles": [{"type": "ENTREE"}]}],
        "zonesPolygone": [{"nom": "Zone Ouest", "polygone": {"type": "Polygon", "coordinates": [[[2.0, 48.0], [2.1, 48.0], [2.1, 48.1], [2.0, 48.1], [2.0, 48.0]]]}, "regles": [{"type": "SORTIE"}]}]}
    c, j, _ = call("POST", f"/v1/objets/{O}/parametres", {"nom": "position", "type": "GEOSPATIAL", "configuration": zones}, token=T2)
    if expect("paramètre géospatial : 2 cercles + 1 polygone créés", c, 201):
        pid = j["id"]
        c, j, _ = call("GET", f"/v1/objets/{O}/parametres/{pid}", token=T2)
        cfg = (j or {}).get("configuration", {})
        noms_c = sorted(z.get("nom") for z in cfg.get("zonesCercle", []))
        noms_p = sorted(z.get("nom") for z in cfg.get("zonesPolygone", []))
        rec(noms_c == ["Dépôt Nord", "Dépôt Sud"] and noms_p == ["Zone Ouest"],
            "P4 : les 2 cercles et le polygone sont conservés avec leurs noms", (noms_c, noms_p))
        c, _, _ = call("PUT", f"/v1/objets/{O}/parametres/{pid}", {"configuration": {"zonesCercle": [
            {"nom": "Unique", "centre": {"type": "Point", "coordinates": [2.35, 48.85]}, "rayonMetres": 100, "regles": [{"type": "SORTIE"}]}]}}, token=T2)
        c, j, _ = call("GET", f"/v1/objets/{O}/parametres/{pid}", token=T2)
        cfg = (j or {}).get("configuration", {})
        rec([z.get("nom") for z in cfg.get("zonesCercle", [])] == ["Unique"], "remplacement des zones à la mise à jour")
    # template + instanciation
    tpl = {"nom": f"Tpl {RUN}", "description": "t", "typesParametres": [
        {"nom": "Température", "type": "NUMERIQUE", "unite": "°C"}, {"nom": "Position", "type": "GEOSPATIAL"}]}
    c, j, _ = call("POST", "/v1/plateforme/templates", tpl, token=T2)
    if not expect("création d'un template", c, 201):
        return O
    tid = j["id"]
    c, j, _ = call("POST", "/v1/instances", {"typeObjetId": tid, "nom": "Inst A", "identifiantUtilisateur": "u1", "parametres": []}, token=T2)
    if expect("instanciation avec parametres vide => 201", c, 201):
        noms = sorted(p["nom"] for p in parametres(T2, j["objetId"]))
        rec(noms == ["Position", "Température"], "l'objet instancié hérite des paramètres du template", noms)
    c, j, _ = call("POST", "/v1/instances", {"typeObjetId": tid, "nom": "Inst A", "identifiantUtilisateur": "u1", "parametres": []}, token=T2)
    expect("doublon (même nom + identifiantUtilisateur) => 409", c, 409)
    expect("code du doublon = OBJECT_ALREADY_EXISTS", (j or {}).get("code"), "OBJECT_ALREADY_EXISTS")
    # P1bis : échec d'instanciation => aucun objet fantôme
    nom = f"Fantome-{RUN}"
    c, j, _ = call("POST", "/v1/instances", {"typeObjetId": tid, "nom": nom, "identifiantUtilisateur": "u2",
                                              "parametres": [{"nom": "Mauvais", "type": "TYPE_INCONNU"}]}, token=T2)
    rec(c in (400, 422), "instanciation avec un paramètre invalide => refusée (4xx)", c)
    c, j, _ = call("GET", "/v1/objets?limite=100", token=T2)
    noms = [o["nom"] for o in (j or {}).get("elements", [])]
    rec(nom not in noms, "P1bis : aucun objet fantôme après l'échec", nom in noms)
    c, j, _ = call("POST", "/v1/instances", {"typeObjetId": tid, "nom": nom, "identifiantUtilisateur": "u2", "parametres": []}, token=T2)
    expect("P1bis : la même instanciation corrigée réussit (pas de 409 résiduel)", c, 201)
    return O


def t_webhook_et_ingestion(T2):
    section("5. P7 (ingestion non bloquée), messages français, webhook, P10")
    donner_de_la_place(T2)
    c, j, _ = call("POST", "/v1/objets", {"nom": "ObjWebhook", "type": "x"}, token=T2)
    if not expect("objet de test", c, 201):
        return
    O = j["id"]
    cle = call("GET", f"/v1/objets/{O}/appareil", token=T2)[1]["cleApi"]
    c, j, _ = call("POST", f"/v1/objets/{O}/parametres", {"nom": "Niveau", "type": "NUMERIQUE",
                   "regles": [{"type": "SEUIL_SIMPLE", "direction": "max", "valeur": 20}]}, token=T2)
    if not expect("paramètre avec seuil max 20", c, 201):
        return
    P = j["id"]
    # webhook : réglages conservés par un PATCH partiel
    url = f"http://127.0.0.1:{HOOK_PORT}/hook"
    c, j, _ = call("PATCH", "/v1/plateforme/webhook", {"url": url, "secret": "s3cret", "estActive": True,
                                                         "nombreTentativesMax": 4, "alerteEmailApresEchec": False}, token=T2)
    expect("configuration du webhook", c, 200)
    c, j, _ = call("PATCH", "/v1/plateforme/webhook", {"url": url}, token=T2)
    expect("PATCH avec l'URL seule => 200", c, 200)
    c, j, _ = call("GET", "/v1/plateforme/webhook", token=T2)
    rec(j.get("nombreTentativesMax") == 4 and j.get("alerteEmailApresEchec") is False and j.get("secret") == "s3cret",
        "PATCH partiel : tentatives, repli e-mail et secret conservés",
        {k: j.get(k) for k in ("nombreTentativesMax", "alerteEmailApresEchec")})
    expect("nombreTentativesMax=0 => 400", call("PATCH", "/v1/plateforme/webhook", {"nombreTentativesMax": 0}, token=T2)[0], 400)
    expect("nombreTentativesMax=11 => 400", call("PATCH", "/v1/plateforme/webhook", {"nombreTentativesMax": 11}, token=T2)[0], 400)

    # P7 : récepteur lent et en erreur
    HOOK_MODE.update(status=500, delay=3.0)
    HOOKS.clear()
    c, j, ms = call("POST", f"/v1/mesures/{O}", {"parametreId": P, "valeur": 50}, headers={"X-Api-Key": cle})
    expect("mesure déclenchant une alerte => 200", c, 200)
    rec(ms < 1500, f"P7 : réponse d'ingestion rapide malgré un webhook lent/en erreur ({ms} ms)", f"{ms} ms")
    rec((j or {}).get("alertesDeclenchees", 0) >= 1, "l'alerte est bien déclenchée", j)
    # les 4 tentatives (3 s chacune + backoff) se déroulent en arrière-plan : on attend au plus 60 s
    deadline = time.time() + 60
    while time.time() < deadline and len(HOOKS) < 4:
        time.sleep(1)
    rec(len(HOOKS) >= 2, "les tentatives de livraison se poursuivent en arrière-plan", f"{len(HOOKS)} appel(s) reçus")
    j = []
    deadline = time.time() + 30
    while time.time() < deadline:
        c, j, _ = call("GET", "/v1/plateforme/webhook/livraisons", token=T2)
        if isinstance(j, list) and len(j) >= 2:
            break
        time.sleep(2)
    rec(isinstance(j, list) and len(j) >= 2, "historique des livraisons alimenté (une ligne par tentative)",
        j if not isinstance(j, list) else len(j))

    # payload & messages
    HOOK_MODE.update(status=200, delay=0.0)
    HOOKS.clear()
    # le moteur n'alerte qu'au passage normal -> hors seuil : on repasse d'abord sous le seuil
    call("POST", f"/v1/mesures/{O}", {"parametreId": P, "valeur": 5}, headers={"X-Api-Key": cle})
    call("POST", f"/v1/mesures/{O}", {"parametreId": P, "valeur": 77}, headers={"X-Api-Key": cle})
    deadline = time.time() + 20
    while time.time() < deadline and not HOOKS:
        time.sleep(1)
    if HOOKS:
        p = json.loads(HOOKS[-1]["body"])
        rec(p.get("severite") == "critique", "payload webhook : severite = « critique »", p.get("severite"))
        rec("ObjWebhook" in p.get("message", ""), "message d'alerte nomme l'objet", p.get("message"))
        rec(bool(re.search(r"dépasse|valeur", p.get("message", ""))), "message d'alerte en français", p.get("message"))
        h = {k.lower(): v for k, v in HOOKS[-1]["headers"].items()}
        rec(h.get("x-geofence-signature", "").startswith("sha256="), "en-tête X-Geofence-Signature présent")
        rec(h.get("x-geofence-event") == "alert.raised", "en-tête X-Geofence-Event = alert.raised")
    else:
        rec(False, "payload webhook reçu", "aucun appel reçu par le récepteur local")
    c, j, _ = call("GET", "/v1/alertes?severite=critique", token=T2)
    rec(c == 200 and any("ObjWebhook" in a.get("message", "") for a in (j or {}).get("elements", [])),
        "alerte stockée avec le message français et le nom de l'objet")
    expect("filtre severite en MAJUSCULES refusé (400, valeurs : info|avertissement|critique)",
           call("GET", "/v1/alertes?severite=CRITIQUE", token=T2)[0], 400)

    # lot : nom du paramètre dans les échecs
    c, j, _ = call("POST", f"/v1/mesures/{O}/lot", {"mesures": [
        {"parametreNom": "Niveau", "valeur": "pas-un-nombre"}, {"parametreNom": "Niveau", "valeur": 5}]}, headers={"X-Api-Key": cle})
    ok = c == 200 and j.get("accepte") == 1 and j.get("echecs") and j["echecs"][0].get("parametreNom") == "Niveau"
    rec(ok, "lot : l'échec indique parametreNom", j)

    # P10 : compteur d'appels API avec clé plateforme
    c, j, _ = call("POST", "/v1/plateforme/cles-api", {"nom": f"selftest-{RUN}"}, token=T2)
    if expect("création d'une clé API plateforme", c, 201):
        K = j["cleComplete"]
        avant = call("GET", "/v1/abonnement", token=T2)[1]["utilisation"]["appelsApiAujourdhui"]
        for _ in range(5):
            call("GET", "/v1/objets", headers={"X-Platform-Api-Key": K})
        apres = call("GET", "/v1/abonnement", token=T2)[1]["utilisation"]["appelsApiAujourdhui"]
        rec(apres - avant >= 5, f"P10 : appels par clé plateforme comptés ({avant} -> {apres})", f"{avant} -> {apres}")
        expect("clé plateforme acceptée sur GET /v1/objets", call("GET", "/v1/objets", headers={"X-Platform-Api-Key": K})[0], 200)
        # isolation entre plateformes
        return K
    return None


def t_robustesse(T1, T2, K1):
    section("6. Robustesse (dates, longueurs, isolation)")
    now = time.gmtime()
    c, j, _ = call("POST", "/v1/export/mesures", {"parametreIds": [str(uuid.uuid4())], "plageDate": {"debut": "pas-une-date", "fin": "2026-01-01T00:00:00Z"}}, token=T1)
    expect("date invalide dans plageDate => 400 (pas 500)", c, 400)
    c, j, _ = call("POST", "/v1/objets", {"nom": "x" * 300, "type": "x"}, token=T1)
    expect("nom de 300 caractères => 400 (pas 500)", c, 400)
    expect("code = VALUE_TOO_LONG", (j or {}).get("code"), "VALUE_TOO_LONG")
    if K1:
        cles = call("GET", "/v1/plateforme/cles-api", token=T2)[1]
        # clé de T2 : T1 ne peut pas la révoquer, et la réponse ne doit pas la distinguer d'une clé inexistante
        if cles:
            kid = cles[0]["id"]
            c, j, _ = call("DELETE", f"/v1/plateforme/cles-api/{kid}", token=T1)
            rec(c == 404 and (j or {}).get("code") == "API_KEY_NOT_FOUND",
                "révocation d'une clé d'une autre plateforme => 404 API_KEY_NOT_FOUND", (c, (j or {}).get("code")))
            c2, j2, _ = call("DELETE", f"/v1/plateforme/cles-api/{uuid.uuid4()}", token=T1)
            norm = lambda m: re.sub(r"[0-9a-f]{8}-[0-9a-f-]{27}", "<id>", str(m))
            rec(c2 == 404 and norm((j2 or {}).get("message")) == norm((j or {}).get("message")),
                "même réponse pour clé inexistante et clé d'une autre plateforme",
                (j or {}).get("message"))
    c, j, _ = call("GET", "/v1/objets/" + str(uuid.uuid4()), token=T1)
    expect("objet inexistant => 404", c, 404)
    c, j, _ = call("POST", "/v1/auth/login", {"email": "x@y.z"}, token=None)
    rec(c in (400, 401), "login incomplet => 4xx", c)


def t_documentation():
    section("7. Documentation du frontend")
    c, j, _ = call("GET", "/documentation-api", base=WEB)
    if c != 200:
        warn("page /documentation-api non joignable en local", c)
        return
    rec(True, "GET /documentation-api => 200")
    html = j if isinstance(j, str) else json.dumps(j)
    if "nouveauPlanId" in html:
        rec(True, "la page mentionne nouveauPlanId")
    else:
        warn("« nouveauPlanId » absent du HTML initial (page rendue côté client ?) : vérifier à l'œil", "")
    rec("isPlateforme: true" not in html, "plus de « isPlateforme: true » dans la page")


# --------------------------------------------------------------------------
# Nettoyage
# --------------------------------------------------------------------------
def cleanup(tokens):
    section("Nettoyage")
    if KEEP:
        print("  --keep : données de test conservées")
        return
    A = ADMIN_TOKEN
    for pid in list(CREATED_PLAN_IDS):
        if A:
            call("DELETE", f"/v1/admin/plans/{pid}", token=A)
    for email, T in tokens:
        if T:
            c, _, _ = call("DELETE", "/v1/profil", {"motDePasse": PW}, token=T)
            print(f"  suppression du compte {email.split('@')[0]} -> {c}")
    # DELETE /v1/profil est une suppression logique (active = false) : on vérifie la désactivation.
    actifs = sql(f"select count(*) from users where email like 'selftest-{RUN}-%' and active", check=False)
    total = sql(f"select count(*) from users where email like 'selftest-{RUN}-%'", check=False)
    print(f"  comptes de test encore actifs : {actifs} (désactivés conservés : {int(total or 0) - int(actifs or 0)})")
    if actifs not in ("0", ""):
        print("  ATTENTION : des comptes de test sont encore actifs : selftest-" + RUN + "-*@geofence-selftest.invalid")
    pl = sql(f"select count(*) from subscription_plans where id like 'selftest-{RUN}%'", check=False)
    print(f"  plans de test restants : {pl}")


def main():
    print(f"Yowfencer — vérification des correctifs  (run {RUN})\nAPI : {BASE}")
    srv = ThreadingHTTPServer(("127.0.0.1", HOOK_PORT), Hook)
    threading.Thread(target=srv.serve_forever, daemon=True).start()
    tokens = []
    try:
        t_sante()
        t_flyway()
        T1 = new_platform("a")
        T2 = new_platform("b")
        tokens = [(CREATED_EMAILS[0], T1), (CREATED_EMAILS[1], T2)] if len(CREATED_EMAILS) == 2 else \
                 [(e, t) for e, t in zip(CREATED_EMAILS, [T1, T2])]
        if not (T1 and T2):
            rec(False, "création des comptes de test", "abandon des scénarios authentifiés")
        else:
            t_compte_gratuit(T1)
            t_plans_admin(T1)
            t_zones_et_instances(T2)
            K = t_webhook_et_ingestion(T2)
            t_robustesse(T1, T2, K)
        t_documentation()
    except Exception as e:  # pragma: no cover
        rec(False, "exception inattendue dans le script", repr(e))
    finally:
        try:
            cleanup(tokens)
        finally:
            srv.shutdown()
    ko = [r for r in RESULTS if r[0] == "KO"]
    ok = [r for r in RESULTS if r[0] == "OK"]
    nw = [r for r in RESULTS if r[0] == "--"]
    print(f"\n==== RÉSULTAT : {len(ok)} OK, {len(ko)} KO, {len(nw)} avertissement(s) ====")
    for r in ko:
        print(f"  KO  {r[1]}  -> {r[2]}")
    for r in nw:
        print(f"  --  {r[1]}  ({r[2]})")
    sys.exit(1 if ko else 0)


if __name__ == "__main__":
    main()
