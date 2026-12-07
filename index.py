import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlparse


ROOT = Path(__file__).resolve().parent
GAME_DATA = {
    "wordSets": {
        "1": [
            "баатар", "ном", "уул", "сар", "ус", "хүүхэд", "гэр", "морь",
            "бүгд", "сайн", "мал", "наран", "цас", "гэрэл", "үүрэг",
        ],
        "2": [
            "цэцэг", "хөдөө", "хөвгүүн", "баяр", "багш", "дуулал", "сүлд",
            "нуур", "тэнгэр", "бодис", "орой", "зам", "дусал", "зургаан",
        ],
        "3": [
            "ирээдүй", "мэргэжил", "байгаль", "эрэлхий", "хөдлөл", "хамтрал",
            "хүчит", "энхрий", "туршлага", "чадвар", "залуус", "уран",
        ],
    },
    "levels": {
        "1": {"spawn": 2200, "speed": 7.2, "duration": 45000, "target": 12},
        "2": {"spawn": 1500, "speed": 9.2, "duration": 50000, "target": 16},
        "3": {"spawn": 1050, "speed": 11.5, "duration": 55000, "target": 20},
    },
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

    def do_GET(self):
        request_path = urlparse(self.path).path
        if request_path == "/api/game-data":
            body = json.dumps(GAME_DATA, ensure_ascii=False)
            self.send_content(200, body, "application/json; charset=utf-8")
            return

        if request_path in ("/", "/index.html"):
            page = (ROOT / "index.html").read_text(encoding="utf-8")
            self.send_content(200, page, "text/html; charset=utf-8")
            return

        self.send_content(404, "Not found", "text/plain; charset=utf-8")

    def log_message(self, format_string, *args):
        print("%s - %s" % (self.address_string(), format_string % args))


def main():
    port = int(os.environ.get("PORT", "4173"))
    server = ThreadingHTTPServer(("127.0.0.1", port), GameRequestHandler)
    print("Кирилл Бэттл: http://127.0.0.1:%s" % port)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nСервер зогслоо.")
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
