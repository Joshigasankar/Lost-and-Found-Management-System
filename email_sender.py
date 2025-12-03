#!/usr/bin/env python3
import sys
import smtplib
from email.mime.text import MIMEText
from email.utils import formatdate

SMTP_SERVER = "smtp.gmail.com"
SMTP_PORT   = 587
EMAIL_USER  = "flost5048@gmail.com"
EMAIL_PASS  = "houz eizf vmke ngte"  # Your app-password

def send_email(to_email, subject, body):
    msg = MIMEText(body)
    msg['From']    = EMAIL_USER
    msg['To']      = to_email
    msg['Subject'] = subject
    msg['Date']    = formatdate(localtime=True)

    try:
        # turn on debug output so you see every SMTP command/response
        with smtplib.SMTP(SMTP_SERVER, SMTP_PORT) as server:
            server.set_debuglevel(1)
            server.ehlo()
            server.starttls()
            server.ehlo()
            server.login(EMAIL_USER, EMAIL_PASS)
            server.send_message(msg)
    except Exception as e:
        print(f"SMTP FAILURE: {e}", file=sys.stderr)
        sys.exit(1)

    print(f"SMTP OK: Email sent to {to_email}")
    sys.exit(0)


if __name__ == "__main__":
    if len(sys.argv) != 4:
        print("Usage: python email_sender.py <to_email> <subject> <body>", file=sys.stderr)
        sys.exit(1)

    to_email = sys.argv[1]
    subject  = sys.argv[2].replace('\\"', '"').replace('\\n', '\n')
    body     = sys.argv[3].replace('\\"', '"').replace('\\n', '\n')

    send_email(to_email, subject, body)
