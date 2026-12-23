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

    print("Success:", data.get('success'))
    print("Count:", data.get('data', {}).get('count', 0))

    items = data.get('data', {}).get('data', [])
    print(f"\n返回了 {len(items)} 条记录")

    if items:
        print("\n第一条数据:")
        first = items[0]
        for key in ['schoolName', 'location', 'majorName', 'historyScore', 'recommendType']:
            val = first.get(key)
            print(f"  {key}: {val}")
    else:
        print("没有返回数据")

except Exception as e:
    print(f"Error: {e}")
