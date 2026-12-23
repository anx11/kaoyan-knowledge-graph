import requests

url = "http://localhost:8080/api/recommend"
params = {
    "targetProvince": "北京",
    "targetMajor": "计算机",
    "userScore": 350
}

try:
    r = requests.get(url, params=params, timeout=30)
    data = r.json()

    print("HTTP Status:", r.status_code)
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

except Exception as e:
    print(f"Error: {e}")
