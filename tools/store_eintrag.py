"""Aktualisiert den Play-Store-Eintrag (de-DE): Titel, Kurz- und Langbeschreibung, App-Symbol, Funktionsgrafik.
Quelle: store/Store-Texte.md, store/icon-512.png, store/feature-graphic-1024x500.png.
Benötigt die Umgebungsvariable PLAY_JSON (Dienstkonto) und PACKAGE."""
import json, os, re, sys
from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

md = open("store/Store-Texte.md", encoding="utf-8").read()
def feld(name):
    m = re.search(r"\*\*" + re.escape(name) + r"[^*]*\*\*\s*(.+)", md)
    return m.group(1).strip()
title = feld("App-Name")
short = feld("Kurzbeschreibung")
full = md.split("## Langbeschreibung", 1)[1].split("## Was ist neu", 1)[0].strip()
assert len(title) <= 30 and len(short) <= 80 and len(full) <= 4000, (len(title), len(short), len(full))
print("Titel:", title, "| Kurz:", len(short), "Zeichen | Lang:", len(full), "Zeichen")

cred = service_account.Credentials.from_service_account_info(
    json.loads(os.environ["PLAY_JSON"]), scopes=["https://www.googleapis.com/auth/androidpublisher"])
svc = build("androidpublisher", "v3", credentials=cred, cache_discovery=False)
pkg = os.environ["PACKAGE"]
edit = svc.edits().insert(packageName=pkg, body={}).execute()["id"]
lang = "de-DE"
svc.edits().listings().update(packageName=pkg, editId=edit, language=lang,
    body={"language": lang, "title": title, "shortDescription": short, "fullDescription": full}).execute()
for typ, pfad in (("icon", "store/icon-512.png"), ("featureGraphic", "store/feature-graphic-1024x500.png")):
    svc.edits().images().deleteall(packageName=pkg, editId=edit, language=lang, imageType=typ).execute()
    svc.edits().images().upload(packageName=pkg, editId=edit, language=lang, imageType=typ,
        media_body=MediaFileUpload(pfad, mimetype="image/png")).execute()
    print("hochgeladen:", typ)
svc.edits().commit(packageName=pkg, editId=edit).execute()
print("Store-Eintrag gespeichert.")
