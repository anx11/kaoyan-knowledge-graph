import urllib.request
import urllib.parse
import json

params = urllib.parse.urlencode({
    "targetProvince": "北京",
    "targetMajor": "计算机",
    "userScore": 350
})
url = f"http://localhost:8080/api/recommend?{params}"

try:
    r = urllib.request.urlopen(url, timeout=30)
    data = json.loads(r.read().decode('utf-8'))

    print("=== 完整响应 ===")
    print(json.dumps(data, ensure_ascii=False, indent=2)[:2000])

except Exception as e:
    print(f"Error: {e}")
