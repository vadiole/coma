import json
from pathlib import Path

STORE = Path(__file__).resolve().parent.parent
RES = STORE.parent / "app/src/main/res/drawable"
xml = json.loads((STORE / "glyphs.json").read_text())["xml"]
(RES / "ic_launcher_monochrome.xml").write_text(xml["themed"])
(RES / "ic_notification.xml").write_text(xml["note"])
