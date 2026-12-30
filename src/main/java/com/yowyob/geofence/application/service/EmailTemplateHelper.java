package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;

/**
 * Utility helper to build beautiful HTML emails themed with Yowfencer colors:
 * Primary: #061939 (Deep Blue)
 * Accent: #f35704 (Orange/Coral)
 */
public class EmailTemplateHelper {

    public static String buildHtmlEmail(String title, String heading, String intro, String content, String actionText, String actionUrl) {
        return buildHtmlEmail(Messages.Lang.FR, title, heading, intro, content, actionText, actionUrl);
    }

    public static String buildHtmlEmail(Messages.Lang lang, String title, String heading, String intro, String content,
                                        String actionText, String actionUrl) {
        String buttonHtml = "";
        if (actionText != null && actionUrl != null) {
            buttonHtml = """
                <div style="margin: 30px 0; text-align: center;">
                    <a href="%s" style="background-color: #f35704; color: #ffffff; text-decoration: none; padding: 12px 30px; font-weight: bold; border-radius: 50px; display: inline-block; box-shadow: 0 4px 10px rgba(243, 87, 4, 0.25); transition: transform 0.2s;">
                        %s
                    </a>
                </div>
            """.formatted(actionUrl, actionText);
        }

        return """
            <!DOCTYPE html>
            <html lang="%s">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>%s</title>
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                        background-color: #f8fafc;
                        color: #1e293b;
                        margin: 0;
                        padding: 0;
                        -webkit-font-smoothing: antialiased;
                    }
                    .email-container {
                        max-width: 600px;
                        margin: 20px auto;
                        background: #ffffff;
                        border-radius: 16px;
                        overflow: hidden;
                        box-shadow: 0 10px 25px rgba(6, 25, 57, 0.05);
                        border: 1px solid rgba(6, 25, 57, 0.08);
                    }
                    .header {
                        background: linear-gradient(135deg, #061939 0%%, #0b2d66 100%%);
                        padding: 40px 30px;
                        text-align: center;
                        border-bottom: 4px solid #f35704;
                    }
                    .logo {
                        font-size: 28px;
                        font-weight: 800;
                        color: #ffffff;
                        letter-spacing: -0.5px;
                        margin: 0;
                    }
                    .logo span {
                        color: #f35704;
                    }
                    .content-body {
                        padding: 40px 30px;
                        line-height: 1.6;
                    }
                    .heading {
                        font-size: 22px;
                        font-weight: 700;
                        color: #061939;
                        margin-top: 0;
                        margin-bottom: 20px;
                    }
                    .intro {
                        font-size: 16px;
                        color: #475569;
                        margin-bottom: 24px;
                    }
                    .main-card {
                        background-color: #f8fafc;
                        border: 1px solid #e2e8f0;
                        border-radius: 12px;
                        padding: 24px;
                        margin: 24px 0;
                    }
                    .footer {
                        background-color: #f1f5f9;
                        padding: 24px 30px;
                        text-align: center;
                        font-size: 13px;
                        color: #64748b;
                        border-top: 1px solid #e2e8f0;
                    }
                    .footer a {
                        color: #f35704;
                        text-decoration: none;
                        font-weight: 600;
                    }
                </style>
            </head>
            <body>
                <div class="email-container">
                    <div class="header">
                        <h1 class="logo">Yow<span>fencer</span></h1>
                    </div>
                    <div class="content-body">
                        <h2 class="heading">%s</h2>
                        <p class="intro">%s</p>
                        %s
                        %s
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 Yowfencer. %s</p>
                        <p>%s</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                Messages.pick(lang, "fr", "en"), title, heading, intro, content, buttonHtml,
                Messages.pick(lang, "Tous droits réservés.", "All rights reserved."),
                Messages.pick(lang, "Cet e-mail automatique a été envoyé suite à une action sur votre compte.",
                        "This automated email was sent following an action on your account."));
    }
}
