"""
更新用户角色
"""
import os
import pymysql

conn = pymysql.connect(
    host='localhost',
    port=3306,
    user=os.environ.get('MYSQL_USER', 'root'),
    password=os.environ.get('MYSQL_PASSWORD', ''),
    database='kaoyan_kg',
    charset='utf8mb4'
)
cursor = conn.cursor()

# 更新角色
cursor.execute("UPDATE users SET role = 'admin' WHERE username = 'admin2'")
conn.commit()
print("已将 admin2 角色更新为 admin")

# 验证
cursor.execute("SELECT id, username, nickname, role FROM users WHERE username = 'admin2'")
print("用户信息:", cursor.fetchone())

cursor.close()
conn.close()
