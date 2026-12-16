import json
import os
import random
import secrets
import sqlite3
import threading
import time
import hashlib
import hmac
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse


ROOT = Path(__file__).resolve().parent
GAME_DATA = {
    "wordSets": {
        "1": [
            "баатар", "ном", "уул", "сар", "ус", "хүүхэд", "гэр", "морь",
            "бүгд", "сайн", "мал", "наран", "цас", "гэрэл", "үүрэг",
            "нар", "гол", "гал", "гар", "өвс", "тал", "мод", "бороо",
            "цаг", "шар", "инээ", "бөмбөг", "амт", "тогло",
        ],
        "2": [
            "цэцэг", "хөдөө", "хөвгүүн", "баяр", "багш", "дуулал", "сүлд",
            "нуур", "тэнгэр", "бодис", "орой", "зам", "дусал", "зургаан",
            "салхи", "далай", "хавар", "хичээл", "хөгжим", "бүтээл",
            "зураг", "баярлах", "цэцэрлэг", "харандаа", "амьдрал", "нөхөрлөл",
        ],
        "3": [
            "ирээдүй", "мэргэжил", "байгаль", "эрэлхий", "хөдлөл", "хамтрал",
            "хүчит", "энхрий", "туршлага", "чадвар", "залуус", "уран",
            "боловсрол", "технологи", "мэдээлэл", "хариуцлага", "санаачилга",
            "судалгаа", "байгууллага", "уламжлал", "эргэцүүлэл", "хамгаалалт",
            "бүтээлчээр", "чиглүүлэгч", "төлөвлөгөө", "хөдөлмөрч",
        ],
        "en": {
            "1": ["hero","book","mountain","sun","water","child","home","horse","good","farm","star","snow","light","river","fire","road"],
            "2": ["flower","village","boy","happy","teacher","song","lake","sky","path","wind","ocean","spring","lesson","music","picture","friendship"],
            "3": ["future","career","nature","effort","emotion","alliance","power","experience","skill","education","technology","information","responsibility","initiative","research","organization"],
        },
        "kk": {
            "1": ["батыр","кітап","тау","күн","су","бала","үй","ат","жақсы","мал","жұлдыз","қар","жарық","өзен","күндіз","қала"],
            "2": ["гүлдер","ауыл","балапан","құттықтау","мұғалім","әнұран","көл","аспан","жол","жел","теңіз","көктем","ұғым","білім","сурет","сүйіспеншілік"],
            "3": ["болашақ","мамандық","табиғат","қоғам","тәжірибе","білім","жауапкершілік","зерттеу","құрылым","дәстүр","инженер","технология","ақпарат","жоспар","еңбек","энергия"],
        },
        "bx": {
            "1": ["баатар","ном","уул","сара","усан","хүбүүн","гэр","морин","сайн","мал","наран","саарһан","гэрэл","гол","гал","модон"],
            "2": ["сэсэг","хөдөө","хүбүүн","баяр","багша","дуулал","кёд","нуур","тэнгэри","зам","салхин","далай","хабар","хичээл","зураг","амитад"],
            "3": ["үридүөгөөр","мэргэжэл","байгал","хамтарал","эрэһэн","туршалга","мэдэхэ","бодлого","дүрэ","энхирэлтэ","технологи","мэдээлэл","хариуцалха","судалгаа","байгуулга","энержи"],
        },
        "zh": {
            "1": ["tai yang","yue liang","shui","huo","shu","jia","shan","he","peng you","xue xiao","hua","mao","gou","hai zi","kuai le","xing xing","ren","tian","di","feng","yu","yun","tu zi","ping guo"],
            "2": ["zao shang","lao shi","tong xue","tu shu guan","cao chang","jia ting","chun tian","yin yue","yan se","dong wu","lv xing","gu shi","bang zhu","wei xiao","tian qi","yun dong","huo che","shui guo","zao fan","gong yuan","dian nao","cheng shi","he liu","shu bao"],
            "3": ["xin xian kong qi","bao hu huan jing","ren zhen xue xi","gong tong nu li","ke xue ji shu","wei lai ji hua","wen hua jiao liu","jie jue wen ti","tuan dui he zuo","bao chi jian kang","hu xiang zun zhong","yong gan chang shi","chuang zao ji hui","fa xian da an","she hui ze ren","chi xu jin bu","bao hu sen lin","xue xi han zi","mei li feng jing","yue du gu shi","fen xiang kuai le","tan suo shi jie","zhen xi shi jian","bang zhu ta ren"],
        },
        "de": {
            "1": ["Haus","Buch","Sonne","Wasser","Freund","Schule","Blume","Katze","Hund","Kind","Berg","Fluss","Stern","Musik","Glück","Baum","Straße","groß","Fußball"],
            "2": ["Morgen","Lehrer","Familie","Spielplatz","Bibliothek","Frühling","Fahrrad","Geschichte","Reise","Natur","Lächeln","Wetter","Zusammen","Abenteuer","Kreativität","Lieblingsfach"],
            "3": ["Verantwortung","Zusammenarbeit","Wissenschaft","Möglichkeiten","Freundlichkeit","Selbstvertrauen","Umweltschutz","Erfahrungen","Entwicklung","Entscheidung","Unabhängigkeit","Wahrscheinlichkeit","Herausforderung","Gemeinschaft","Lösungsansatz","Zukunftsplanung"],
        },
        "ko": {
            "1": ["haneul","bada","mul","bul","chaek","jip","san","gang","chingu","hakgyo","kkot","goyangi","gangaji","ai","haengbok","byeol","dal","mun","bap","cha","gil","son","kkum","ppang"],
            "2": ["achim","seonsaengnim","haksaeng","doseogwan","undongjang","gajok","bomnal","eumak","saekkkal","dongmul","yeohaeng","iyagi","doum","useum","nalssi","undong","baram","namu","gureum","gichayeok","undonghwa","saengilnal","sijang","badatga"],
            "3": ["sinseonhan gonggi","hwangyeong boho","yeolsimhi gongbu","hamkke noryeok","gwahak gisul","mirae gyehoek","munhwa gyoryu","munje haegyeol","timwokeu","geongang jikigi","seoro jonjung","yonggi itge dojeon","gihoe mandeulgi","jeongdap chatgi","sahoejeok chaegim","kkujunhan baljeon","supeul jikigi","hangeureul baeugi","chaegeul ilgi","maeumeul nanugi","siganeul akkigi","saeroun gil chatgi","chingureul dopgi","jayeoneul saranghagi"],
        },
    },
    "levels": {
        "1": {"spawn": 2600, "speed": 5.0, "duration": 45000, "target": 12},
        "2": {"spawn": 1450, "speed": 9.2, "duration": 50000, "target": 16},
        "3": {"spawn": 800, "speed": 15.0, "duration": 55000, "target": 20},
    },
}
RACE_WORDS = {
    "mn": list(dict.fromkeys(GAME_DATA["wordSets"]["1"] + GAME_DATA["wordSets"]["2"] + GAME_DATA["wordSets"]["3"])),
    "en": list(dict.fromkeys(GAME_DATA["wordSets"]["en"]["1"] + GAME_DATA["wordSets"]["en"]["2"] + GAME_DATA["wordSets"]["en"]["3"])),
    "kk": list(dict.fromkeys(GAME_DATA["wordSets"]["kk"]["1"] + GAME_DATA["wordSets"]["kk"]["2"] + GAME_DATA["wordSets"]["kk"]["3"])),
    "bx": list(dict.fromkeys(GAME_DATA["wordSets"]["bx"]["1"] + GAME_DATA["wordSets"]["bx"]["2"] + GAME_DATA["wordSets"]["bx"]["3"])),
    "zh": list(dict.fromkeys(GAME_DATA["wordSets"]["zh"]["1"] + GAME_DATA["wordSets"]["zh"]["2"] + GAME_DATA["wordSets"]["zh"]["3"])),
    "de": list(dict.fromkeys(GAME_DATA["wordSets"]["de"]["1"] + GAME_DATA["wordSets"]["de"]["2"] + GAME_DATA["wordSets"]["de"]["3"])),
    "ko": list(dict.fromkeys(GAME_DATA["wordSets"]["ko"]["1"] + GAME_DATA["wordSets"]["ko"]["2"] + GAME_DATA["wordSets"]["ko"]["3"])),
}
GERMAN_ASCII_MAP = str.maketrans({"ä": "ae", "ö": "oe", "ü": "ue", "ß": "ss", "Ä": "Ae", "Ö": "Oe", "Ü": "Ue", "ẞ": "SS"})
RACE_LOCK = threading.Lock()
RACE_ROOMS = {}
MAX_RACERS = 8
ROOM_TTL_SECONDS = 4 * 60 * 60
DB_PATH = Path(os.environ.get("GAME_DB_PATH", str(ROOT / ".data" / "typing-battle.sqlite3")))


def initialize_database():
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(DB_PATH) as connection:
        connection.execute("""
            CREATE TABLE IF NOT EXISTS race_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nickname TEXT NOT NULL,
                wpm INTEGER NOT NULL,
                accuracy INTEGER NOT NULL,
                language TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)
        connection.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                email TEXT NOT NULL UNIQUE,
                password_salt TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)
        connection.execute("""
            CREATE TABLE IF NOT EXISTS auth_sessions (
                token TEXT PRIMARY KEY,
                user_id INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(user_id) REFERENCES users(id)
            )
        """)


def get_race_leaderboard():
    with sqlite3.connect(DB_PATH) as connection:
        rows = connection.execute(
            "SELECT nickname, wpm, accuracy, language, created_at "
            "FROM race_results ORDER BY wpm DESC, accuracy DESC, created_at ASC LIMIT 20"
        ).fetchall()
    return [
        {"name": row[0], "wpm": row[1], "accuracy": row[2], "language": row[3], "finishedAt": row[4]}
        for row in rows
    ]


def hash_password(password, salt):
    return hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt.encode("utf-8"), 120000).hex()


def clean_auth_username(value):
    username = " ".join(str(value or "").split()).strip()
    if not 2 <= len(username) <= 18:
        raise ValueError("Хэрэглэгчийн нэр 2-18 тэмдэгт байх ёстой.")
    return username


def clean_auth_email(value):
    email = str(value or "").strip().lower()
    if "@" not in email or "." not in email or len(email) > 120:
        raise ValueError("И-мэйл хаягаа зөв оруулна уу.")
    return email


def clean_nickname(value):
    nickname = " ".join(str(value or "").split()).strip()
    if not nickname or len(nickname) > 18:
        raise ValueError("Nickname must be between 1 and 18 characters.")
    if any(ord(character) < 32 for character in nickname):
        raise ValueError("Nickname contains invalid characters.")
    return nickname


def to_german_ascii(text):
    return text.translate(GERMAN_ASCII_MAP)


def new_race_room(nickname, language, duration):
    room_code = secrets.token_hex(3).upper()
    while room_code in RACE_ROOMS:
        room_code = secrets.token_hex(3).upper()
    player_id = secrets.token_hex(8)
    token = secrets.token_urlsafe(24)
    words = random.choices(RACE_WORDS[language], k=50)
    now = time.time()
    player = {
        "id": player_id,
        "token": token,
        "name": nickname,
        "progress": 0,
        "progressPercent": 0,
        "typed": "",
        "wpm": 0,
        "accuracy": 100,
        "finished": False,
        "lastSeen": now,
    }
    separator = " "
    text = separator.join(words)
    room = {
        "code": room_code,
        "host": player_id,
        "language": language,
        "duration": duration,
        "text": text,
        "asciiText": to_german_ascii(text) if language == "de" else text,
        "status": "waiting",
        "createdAt": now,
        "updatedAt": now,
        "startedAt": None,
        "players": [player],
        "recorded": set(),
    }
    RACE_ROOMS[room_code] = room
    return room, player


def race_snapshot(room, player):
    now = time.time()
    if room["status"] == "countdown" and now >= room["startedAt"]:
        room["status"] = "running"
    if room["status"] in ("running", "countdown") and room["startedAt"] is not None:
        end_time = room["startedAt"] + room["duration"]
        timed_out = now >= end_time
        if timed_out or all(item["finished"] for item in room["players"]):
            room["status"] = "finished"
            with sqlite3.connect(DB_PATH) as connection:
                for racer in room["players"]:
                    eligible = racer["finished"] or (timed_out and racer["progress"] > 0)
                    if eligible and racer["id"] not in room["recorded"]:
                        connection.execute(
                            "INSERT INTO race_results (nickname, wpm, accuracy, language, created_at) "
                            "VALUES (?, ?, ?, ?, ?)",
                            (racer["name"], racer["wpm"], racer["accuracy"], room["language"], int(now)),
                        )
                        room["recorded"].add(racer["id"])
    room["updatedAt"] = now
    return {
        "code": room["code"],
        "language": room["language"],
        "duration": room["duration"],
        "text": room["text"],
        "asciiText": room["asciiText"],
        "status": room["status"],
        "startedAt": room["startedAt"],
        "hostId": room["host"],
        "playerId": player["id"],
        "players": [
            {
                "id": racer["id"],
                "name": racer["name"],
                "progress": racer["progress"],
                "progressPercent": racer["progressPercent"],
                "wpm": racer["wpm"],
                "accuracy": racer["accuracy"],
                "finished": racer["finished"],
            }
            for racer in sorted(room["players"], key=lambda item: (-item["progress"], -item["wpm"]))
        ],
    }


class GameRequestHandler(BaseHTTPRequestHandler):
    def send_content(self, status, content, content_type):
        body = content.encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.end_headers()
        self.wfile.write(body)

    def send_json(self, status, payload):
        self.send_content(status, json.dumps(payload, ensure_ascii=False), "application/json; charset=utf-8")

    def read_json(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length < 1 or length > 8192:
            raise ValueError("Invalid request body size.")
        try:
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as error:
            raise ValueError("Request body must be valid JSON.") from error
        if not isinstance(payload, dict):
            raise ValueError("Request body must be a JSON object.")
        return payload

    def clean_expired_rooms(self):
        cutoff = time.time() - ROOM_TTL_SECONDS
        for code in list(RACE_ROOMS):
            if RACE_ROOMS[code]["updatedAt"] < cutoff:
                del RACE_ROOMS[code]

    def do_GET(self):
        parsed_url = urlparse(self.path)
        request_path = parsed_url.path
        if request_path == "/api/game-data":
            self.send_json(200, GAME_DATA)
            return

        if request_path == "/api/auth/me":
            token = self.headers.get("Authorization", "").removeprefix("Bearer ").strip()
            with sqlite3.connect(DB_PATH) as connection:
                row = connection.execute(
                    "SELECT users.username, users.email FROM auth_sessions "
                    "JOIN users ON users.id = auth_sessions.user_id WHERE auth_sessions.token = ?",
                    (token,),
                ).fetchone()
            if not token or not row:
                self.send_json(401, {"error": "Нэвтэрнэ үү."})
                return
            self.send_json(200, {"user": {"username": row[0], "email": row[1]}})
            return

        if request_path == "/game-data.json":
            self.send_json(200, GAME_DATA)
            return

        if request_path == "/api/races/leaderboard":
            self.send_json(200, {"results": get_race_leaderboard()})
            return

        if request_path.startswith("/api/races/"):
            room_code = request_path.rsplit("/", 1)[-1].upper()
            token = parse_qs(parsed_url.query).get("token", [""])[0]
            with RACE_LOCK:
                self.clean_expired_rooms()
                room = RACE_ROOMS.get(room_code)
                player = next((item for item in room["players"] if secrets.compare_digest(item["token"], token)), None) if room else None
                if not room or not player:
                    self.send_json(404, {"error": "Race room not found. Check the code and join again."})
                    return
                player["lastSeen"] = time.time()
                self.send_json(200, race_snapshot(room, player))
            return

        if request_path == "/manifest.webmanifest":
            self.send_content(
                200,
                (ROOT / "manifest.webmanifest").read_text(encoding="utf-8"),
                "application/manifest+json",
            )
            return

        if request_path == "/icon.svg":
            self.send_content(200, (ROOT / "icon.svg").read_text(encoding="utf-8"), "image/svg+xml")
            return

        if request_path == "/sw.js":
            self.send_content(200, (ROOT / "sw.js").read_text(encoding="utf-8"), "application/javascript; charset=utf-8")
            return

        if request_path in ("/", "/index.html"):
            page = (ROOT / "index.html").read_text(encoding="utf-8")
            self.send_content(200, page, "text/html; charset=utf-8")
            return

        self.send_content(404, "Not found", "text/plain; charset=utf-8")

    def do_POST(self):
        request_path = urlparse(self.path).path
        try:
            payload = self.read_json()
        except (ValueError, TypeError) as error:
            self.send_json(400, {"error": str(error)})
            return

        if request_path in ("/api/auth/signup", "/api/auth/login", "/api/auth/logout"):
            try:
                if request_path == "/api/auth/logout":
                    token = str(payload.get("token", ""))
                    with sqlite3.connect(DB_PATH) as connection:
                        connection.execute("DELETE FROM auth_sessions WHERE token = ?", (token,))
                    self.send_json(200, {"ok": True})
                    return

                email = clean_auth_email(payload.get("email"))
                password = str(payload.get("password", ""))
                if len(password) < 6:
                    raise ValueError("Нууц үг дор хаяж 6 тэмдэгт байх ёстой.")

                with sqlite3.connect(DB_PATH) as connection:
                    if request_path == "/api/auth/signup":
                        username = clean_auth_username(payload.get("username"))
                        salt = secrets.token_hex(16)
                        password_hash = hash_password(password, salt)
                        try:
                            cursor = connection.execute(
                                "INSERT INTO users (username, email, password_salt, password_hash, created_at) "
                                "VALUES (?, ?, ?, ?, ?)",
                                (username, email, salt, password_hash, int(time.time())),
                            )
                        except sqlite3.IntegrityError:
                            raise ValueError("Энэ хэрэглэгчийн нэр эсвэл имэйл бүртгэлтэй байна.")
                        user_id = cursor.lastrowid
                    else:
                        row = connection.execute(
                            "SELECT id, username, password_salt, password_hash FROM users WHERE email = ?",
                            (email,),
                        ).fetchone()
                        if not row:
                            raise ValueError("И-мэйл эсвэл нууц үг буруу байна.")
                        actual_hash = hash_password(password, row[2])
                        if not hmac.compare_digest(actual_hash, row[3]):
                            raise ValueError("И-мэйл эсвэл нууц үг буруу байна.")
                        user_id = row[0]
                        username = row[1]

                    token = secrets.token_urlsafe(32)
                    connection.execute(
                        "INSERT INTO auth_sessions (token, user_id, created_at) VALUES (?, ?, ?)",
                        (token, user_id, int(time.time())),
                    )
                self.send_json(200 if request_path.endswith("/login") else 201, {
                    "token": token,
                    "user": {"username": username, "email": email},
                })
            except (TypeError, ValueError) as error:
                self.send_json(400, {"error": str(error)})
            return

        if request_path == "/api/races/create":
            try:
                nickname = clean_nickname(payload.get("name"))
                language = payload.get("language", "mn")
                duration = int(payload.get("duration", 60))
                if language not in RACE_WORDS:
                    raise ValueError("Unsupported language.")
                if duration not in (15, 30, 60):
                    raise ValueError("Race duration must be 15, 30, or 60 seconds.")
                with RACE_LOCK:
                    self.clean_expired_rooms()
                    room, player = new_race_room(nickname, language, duration)
                    response = race_snapshot(room, player)
                    response["token"] = player["token"]
                self.send_json(201, response)
            except (TypeError, ValueError) as error:
                self.send_json(400, {"error": str(error)})
            return

        if request_path == "/api/races/join":
            try:
                nickname = clean_nickname(payload.get("name"))
                room_code = str(payload.get("code", "")).strip().upper()
                with RACE_LOCK:
                    self.clean_expired_rooms()
                    room = RACE_ROOMS.get(room_code)
                    if not room:
                        raise LookupError("Room not found. Check the room code.")
                    if room["status"] != "waiting":
                        raise ValueError("This race has already started.")
                    if len(room["players"]) >= MAX_RACERS:
                        raise ValueError("This room is full.")
                    if any(item["name"].casefold() == nickname.casefold() for item in room["players"]):
                        raise ValueError("That nickname is already in this room.")
                    player = {
                        "id": secrets.token_hex(8),
                        "token": secrets.token_urlsafe(24),
                        "name": nickname,
                        "progress": 0,
                        "typed": "",
                        "wpm": 0,
                        "accuracy": 100,
                        "finished": False,
                        "lastSeen": time.time(),
                    }
                    room["players"].append(player)
                    room["updatedAt"] = time.time()
                    response = race_snapshot(room, player)
                    response["token"] = player["token"]
                self.send_json(201, response)
            except LookupError as error:
                self.send_json(404, {"error": str(error)})
            except (TypeError, ValueError) as error:
                self.send_json(400, {"error": str(error)})
            return

        if request_path in ("/api/races/start", "/api/races/progress"):
            room_code = str(payload.get("code", "")).strip().upper()
            token = str(payload.get("token", ""))
            with RACE_LOCK:
                room = RACE_ROOMS.get(room_code)
                player = next((item for item in room["players"] if secrets.compare_digest(item["token"], token)), None) if room else None
                if not room or not player:
                    self.send_json(404, {"error": "Race room not found. Check the code and join again."})
                    return
                if request_path.endswith("/start"):
                    if player["id"] != room["host"]:
                        self.send_json(403, {"error": "Only the room host can start the race."})
                        return
                    if room["status"] != "waiting":
                        self.send_json(409, {"error": "This race has already started."})
                        return
                    if len(room["players"]) < 2:
                        self.send_json(409, {"error": "Invite at least one more player before starting."})
                        return
                    room["startedAt"] = time.time() + 3
                    room["status"] = "countdown"
                    room["updatedAt"] = time.time()
                else:
                    if room["status"] not in ("countdown", "running"):
                        self.send_json(409, {"error": "This race is not accepting progress."})
                        return
                    if room["status"] == "countdown" and time.time() < room["startedAt"]:
                        self.send_json(409, {"error": "Wait for the countdown before typing."})
                        return
                    try:
                        typed_value = payload.get("typed", "")
                        if not isinstance(typed_value, str):
                            raise ValueError("Invalid race progress.")
                        typed = typed_value[:max(len(room["text"]), len(room["asciiText"]))]
                    except (TypeError, ValueError):
                        self.send_json(400, {"error": "Invalid race progress."})
                        return
                    targets = [room["text"]]
                    if room["asciiText"] != room["text"]:
                        targets.append(room["asciiText"])
                    expected = max(
                        targets,
                        key=lambda candidate: (
                            sum(actual == target for actual, target in zip(typed, candidate)),
                            candidate.startswith(typed),
                            -abs(len(candidate) - len(typed)),
                        ),
                    )
                    correct = sum(actual == target for actual, target in zip(typed, expected))
                    now = time.time()
                    elapsed_minutes = max((now - room["startedAt"]) / 60, 1 / 120)
                    player["typed"] = typed
                    player["progress"] = len(typed)
                    player["progressPercent"] = min(100, len(typed) / len(expected) * 100) if expected else 0
                    player["wpm"] = min(300, round(correct / 5 / elapsed_minutes))
                    player["accuracy"] = round(correct / len(typed) * 100) if typed else 100
                    player["finished"] = typed in targets
                    player["lastSeen"] = time.time()
                    room["updatedAt"] = time.time()
                self.send_json(200, race_snapshot(room, player))
            return

        self.send_json(404, {"error": "Not found."})

    def log_message(self, format_string, *args):
        print("%s - %s" % (self.address_string(), format_string % args))


def main():
    port = int(os.environ.get("PORT", "4173"))
    host = os.environ.get("HOST", "0.0.0.0")
    initialize_database()
    server = ThreadingHTTPServer((host, port), GameRequestHandler)
    print("Кирилл Бэттл: http://%s:%s" % (host, port))
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nСервер зогслоо.")
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
