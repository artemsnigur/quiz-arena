"""Fills an empty quiz_arena.db with test data, using only the REST API.

Usage: start the server with no quiz_arena.db (it creates the admin and the subjects),
then run: python3 scripts/seed_test_data.py
"""
import base64, json, sys, time, uuid, urllib.request, urllib.error
from datetime import datetime, timedelta, timezone

B = "http://localhost:8080/api/v1"
PASSWORD = "Passw0rd!"


def make_pdf(lines):
    """Minimal one-page PDF (Helvetica, WinAnsi) with the given text lines."""
    content = "BT /F1 12 Tf 60 780 Td 16 TL\n"
    for line in lines:
        safe = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        content += f"({safe}) Tj T*\n"
    content += "ET"
    stream = content.encode("cp1252")
    objs = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
        b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream",
    ]
    out = b"%PDF-1.4\n"
    offsets = []
    for i, o in enumerate(objs, 1):
        offsets.append(len(out))
        out += f"{i} 0 obj\n".encode() + o + b"\nendobj\n"
    xref = len(out)
    out += f"xref\n0 {len(objs) + 1}\n0000000000 65535 f \n".encode()
    for off in offsets:
        out += f"{off:010d} 00000 n \n".encode()
    out += f"trailer\n<< /Size {len(objs) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    return out


def call(method, path, token=None, body=None, basic=None, files=None, fields=None, expect=(200, 201, 204)):
    h, data = {}, None
    if token:
        h["Authorization"] = "Bearer " + token
    if basic:
        h["Authorization"] = "Basic " + base64.b64encode(basic.encode()).decode()
    if body is not None:
        data = json.dumps(body).encode()
        h["Content-Type"] = "application/json"
    if files:
        bnd = uuid.uuid4().hex
        parts = b""
        for k, v in (fields or {}).items():
            parts += f'--{bnd}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode()
        for k, (fn, content) in files.items():
            parts += (f'--{bnd}\r\nContent-Disposition: form-data; name="{k}"; filename="{fn}"\r\n'
                      f"Content-Type: application/octet-stream\r\n\r\n").encode() + content + b"\r\n"
        data = parts + f"--{bnd}--\r\n".encode()
        h["Content-Type"] = "multipart/form-data; boundary=" + bnd
    req = urllib.request.Request(B + path, data=data, headers=h, method=method)
    try:
        r = urllib.request.urlopen(req)
        code, raw = r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        code, raw = e.code, e.read().decode()
    if code not in expect:
        sys.exit(f"FAILED {method} {path}: {code} {raw}")
    return json.loads(raw) if raw else None


# ----- users -----
students = {
    "ana":   ("ana.silva@alunos.isec.pt", "Ana Silva", "LEI"),
    "bruno": ("bruno.costa@alunos.isec.pt", "Bruno Costa", "LEI"),
    "carla": ("carla.santos@alunos.isec.pt", "Carla Santos", "LEI"),
    "diogo": ("diogo.ferreira@alunos.isec.pt", "Diogo Ferreira", "LEI"),
    "eva":   ("eva.martins@isec.pt", "Eva Martins", "LEI"),
}
tok = {}
for key, (email, name, course) in students.items():
    call("POST", "/auth/register", body={"email": email, "name": name, "course": course, "password": PASSWORD})
    tok[key] = call("POST", "/auth/login", basic=f"{email}:{PASSWORD}")["token"]

subjects = {s["name"]: s["id"] for s in call("GET", "/subjects", token=tok["ana"])}
PD = subjects["Programação Distribuída"]
BD = subjects["Bases de Dados"]
GPS = subjects["Gestão de Projetos de Software"]
PW = subjects["Programação Web"]

enroll = {"ana": [PD, GPS, PW], "bruno": [PD, BD], "carla": [PD, GPS, BD], "diogo": [PD, PW], "eva": [BD]}
for key, ids in enroll.items():
    call("PUT", "/me/subjects", token=tok[key], body={"subjectIds": ids})

# ----- rooms -----
r_pd = call("POST", "/rooms", token=tok["ana"], body={"name": "PD - Web services revision", "subjectId": PD, "visibility": "PUBLIC"})
r_bd = call("POST", "/rooms", token=tok["bruno"], body={"name": "BD - SQL study group", "subjectId": BD, "visibility": "PRIVATE", "password": "bd2026"})
r_gps = call("POST", "/rooms", token=tok["carla"], body={"name": "GPS - Exam preparation", "subjectId": GPS, "visibility": "PUBLIC"})

for key in ("bruno", "carla", "diogo"):
    call("POST", "/rooms/join", token=tok[key], body={"code": r_pd["code"]})
for key in ("carla", "eva"):
    call("POST", "/rooms/join", token=tok[key], body={"code": r_bd["code"], "password": "bd2026"})
call("POST", "/rooms/join", token=tok["ana"], body={"code": r_gps["code"]})

# ----- documents -----
pdf_rest = make_pdf([
    "Distributed Programming - REST web services",
    "",
    "A REST web service identifies each resource by a URI.",
    "URIs should not contain verbs; they use lower-case letters and hyphens.",
    "An endpoint is an HTTP verb combined with a URI.",
    "The most common verbs are GET, POST, PUT and DELETE.",
    "All of these verbs except POST are idempotent.",
    "The API should be stateless: each request carries all the information it needs.",
    "The usual format for exchanging data is JSON.",
    "Responses should use fitting HTTP status codes (200, 201, 400, 404, ...).",
    "HATEOAS: responses can include links to other resources.",
    "OpenAPI describes the contract between client and server in JSON or YAML.",
])
pdf_jwt = make_pdf([
    "Distributed Programming - HTTP authentication",
    "",
    "In basic authentication the client sends Authorization: Basic base64(user:password).",
    "A JWT has three parts separated by dots: header, payload and signature.",
    "HS256 uses a shared secret key; RS256 signs with a private key.",
    "With RS256 the server verifies the signature with the public key.",
    "The token is sent with each request in the header Authorization: Bearer <token>.",
    "Without HTTPS, attackers can intercept cookies and tokens.",
])
txt_sql = ("Databases - SQL summary\n\n"
           "SELECT chooses the columns; WHERE filters the rows.\n"
           "JOIN connects tables through foreign keys.\n"
           "GROUP BY groups rows and HAVING filters the groups.\n"
           "A primary key identifies each row uniquely.\n").encode("utf-8")
txt_gps = ("Software Project Management - Scrum\n\n"
           "A Sprint is a fixed period of work, usually 2 to 4 weeks.\n"
           "The Product Backlog is the ordered list of everything the product needs.\n"
           "The Daily Scrum is a 15-minute team meeting every day.\n").encode("utf-8")

d_rest = call("POST", f"/rooms/{r_pd['id']}/documents", token=tok["ana"], files={"file": ("pd-web-services.pdf", pdf_rest)})
d_jwt = call("POST", f"/rooms/{r_pd['id']}/documents", token=tok["ana"], files={"file": ("pd-http-authentication.pdf", pdf_jwt)})
call("POST", f"/rooms/{r_bd['id']}/documents", token=tok["bruno"], files={"file": ("bd-sql-summary.txt", txt_sql)})
call("POST", "/documents", token=tok["carla"], files={"file": ("gps-scrum.txt", txt_gps)}, fields={"subjectId": GPS})

# wait for the background text extraction (TextExtractionService)
for _ in range(20):
    docs = call("GET", f"/rooms/{r_pd['id']}/documents", token=tok["ana"])
    if all(d["textStatus"] == "READY" for d in docs):
        break
    time.sleep(0.5)
else:
    sys.exit("documents not READY: " + json.dumps(docs))

# ----- quiz in the PD room -----
def q(text, options, correct, explanation, ref, excerpt, doc):
    return {"text": text, "options": options, "correctOption": correct, "explanation": explanation,
            "hint": None, "sourceExcerpt": excerpt, "sourceRef": ref, "sourceDocumentId": doc}

questions = [
    q("Which of these HTTP verbs is not idempotent?", ["GET", "PUT", "POST", "DELETE"], 2,
      "Repeating a POST can create several resources; the other verbs always give the same result.",
      "Page 1", "All of these verbs except POST are idempotent.", d_rest["id"]),
    q("What is an endpoint in a REST API?", ["A database table", "An HTTP verb plus a URI",
      "A JSON file", "A mock server"], 1,
      "An endpoint joins the verb (GET, POST, ...) with the URI of the resource.",
      "Page 1", "An endpoint is an HTTP verb combined with a URI.", d_rest["id"]),
    q("What does it mean that an API is stateless?", ["The server keeps a session for each client",
      "Each request carries all the information it needs", "The API uses no database", "It accepts only GET requests"], 1,
      "The server keeps no communication state; the context stays with the client.",
      "Page 1", "The API should be stateless: each request carries all the information it needs.", d_rest["id"]),
    q("With RS256, which key does the server use to verify the JWT signature?", ["The private key",
      "The public key", "The user's password", "A shared secret key"], 1,
      "RS256 is asymmetric: it signs with the private key and verifies with the public key.",
      "Page 1", "With RS256 the server verifies the signature with the public key.", d_jwt["id"]),
    q("How many parts does a JWT have?", ["Two", "Three", "Four", "One"], 1,
      "Header, payload and signature, separated by dots.",
      "Page 1", "A JWT has three parts separated by dots: header, payload and signature.", d_jwt["id"]),
]
expires = (datetime.now(timezone.utc) + timedelta(days=6)).strftime("%Y-%m-%dT%H:%M:%SZ")
quiz = call("POST", f"/rooms/{r_pd['id']}/quizzes", token=tok["ana"], body={
    "title": "Web services and authentication", "documentIds": [d_rest["id"], d_jwt["id"]],
    "difficulty": "MEDIUM", "devilsAdvocateMode": False, "secondsPerQuestion": 60,
    "expiresAt": expires, "questions": questions})

# ----- attempts: bruno and carla finish, diogo stops in the middle -----
base = f"/rooms/{r_pd['id']}/quizzes/{quiz['id']}/attempts/me"
plans = {"bruno": [2, 1, 1, 1, 1], "carla": [2, 1, 0, 1, 2], "diogo": [0, 1]}
for key, choices in plans.items():
    call("POST", base, token=tok[key])
    for choice in choices:
        nq = call("GET", base + "/next-question", token=tok[key])
        call("POST", base + "/answers", token=tok[key], body={"questionId": nq["questionId"], "chosenOption": choice})

for key in plans:
    a = call("GET", base, token=tok[key])
    print(f"{key}: {a['status']} {a['answered']}/{a['total']}" + (f" score {a['score']}" if "score" in a else ""))
print("rooms:", r_pd["code"], r_bd["code"], r_gps["code"])
print("quiz:", quiz["id"], "expires", expires)
