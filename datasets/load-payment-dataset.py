#!/usr/bin/env python3
import json
import sys
from pathlib import Path
from urllib import request, error

BASE_URL = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
DATASET = Path(__file__).with_name("payment-authorizations.jsonl")
OUTPUT_DIR = Path(__file__).with_name("output")
OUTPUT_DIR.mkdir(exist_ok=True)

def post_json(path, payload):
    body = json.dumps(payload).encode("utf-8")
    req = request.Request(
        f"{BASE_URL}{path}",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with request.urlopen(req, timeout=20) as response:
            return response.status, json.loads(response.read().decode("utf-8"))
    except error.HTTPError as exc:
        raw = exc.read().decode("utf-8")
        try:
            parsed = json.loads(raw)
        except json.JSONDecodeError:
            parsed = {"raw": raw}
        return exc.code, parsed

results = []
for line in DATASET.read_text(encoding="utf-8").splitlines():
    if not line.strip():
        continue
    record = json.loads(line)
    capture = bool(record.pop("captureIfAuthorized", False))
    auth_status, auth_body = post_json("/v1/payments/authorizations", record)
    item = {"authorizationStatus": auth_status, "authorization": auth_body}
    if capture and auth_status == 201 and auth_body.get("status") == "AUTHORIZED":
        payment_id = auth_body["paymentId"]
        cap_status, cap_body = post_json(f"/v1/payments/{payment_id}/capture", {})
        item["captureStatus"] = cap_status
        item["capture"] = cap_body
    results.append(item)

output = OUTPUT_DIR / "load-results.json"
output.write_text(json.dumps(results, indent=2, ensure_ascii=False), encoding="utf-8")
print(f"Loaded {len(results)} dataset records. Results: {output}")
