Un DEVELOPPEUR peut creer une ou plusieurs plateformes. voici les attributs d'une plateforme

-> nom
-> description (qui peut etre vide)

des attributs lies au systeme
-> date de creation,
-> est ce que le compte est actif?
etc

apres la creation d'une plateforme (par le developpeur) il doit renseigner un webhook avec les attributs suivants :
-> url
-> secret
-> actif?
-> created at?

ayant un developpeur, on peut chercher combien il a de plateformes, combien actives, combien non actives.etc bref tout savoir sur ses plateformes

lis un peu mon fichier  .gitlab-ci. lors de tous mes pushs, je recois un mail d'echec des pipelines ecris un gitlabci simple qui n'echouera pas

Une fois la plateforme creee, cette derniere peut enregistrer des objets (nom de l'objet, identificateur). il faut noter que le champ identificateur n'est pas le champ id! mais ce champ est aussi un uuid fourni par la plateforme (c'est avec cela qu'elle reconnait l'objet) mais nous aurons aussi le champ id par lequel l'objet est reconnu dans notre api. en plus de cela, des champs pour le sys (created at etc). une plateforme peut avoir plusieurs objets (conformement aux abonnements, voir le fichier subscription-description)

une fois l'objet cree on  peut enregistrer un dispositif pour cet objet. le dispositif a (nom, est actif?, created at et son id).

un objet a plusieurs parametres. on distingue trois types de parametres. il y a  une grande classe de parametres avec les attributs suivants :; 
- nom, derniere valeur (qui est un json), created at et d'autres attributs systemes
trois classes de parametre filles heritent de cette classe : 
- la classe des parametres numeriques 
- la classe des parametres chaines
- la classe des parametres geospatiaux
chaque type de parametre dans sa propre table

un objet peut avoir plusieus parametres de meme types


