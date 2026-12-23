"""
创建管理员用户
"""
import os
from neo4j import GraphDatabase
import pymysql

# BCrypt 哈希 (预计算，对 "admin123")
bcrypt_hash = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"

# 1. MySQL 创建用户
print("正在连接 MySQL...")
conn = pymysql.connect(
    host='localhost',
    port=3306,
    user=os.environ.get('MYSQL_USER', 'root'),
    password=os.environ.get('MYSQL_PASSWORD', ''),
    database='kaoyan_kg',
    charset='utf8mb4'
)
cursor = conn.cursor()

# 检查是否存在
cursor.execute('SELECT id FROM users WHERE username = %s', ('admin',))
existing = cursor.fetchone()

if existing:
    print('管理员已存在，更新密码...')
    cursor.execute(
        'UPDATE users SET password = %s, role = %s, nickname = %s WHERE username = %s',
        (bcrypt_hash, 'admin', '管理员', 'admin')
    )
    user_id = existing[0]
    print(f'已更新用户 ID: {user_id}')
else:
    cursor.execute(
        'INSERT INTO users (username, password, nickname, role) VALUES (%s, %s, %s, %s)',
        ('admin', bcrypt_hash, '管理员', 'admin')
    )
    user_id = cursor.lastrowid
    print(f'管理员创建成功! ID: {user_id}')

conn.commit()
cursor.close()
conn.close()

# 2. Neo4j 创建影子节点
print("\n正在连接 Neo4j...")
driver = GraphDatabase.driver('bolt://localhost:7687', auth=(os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', '')))
with driver.session() as session:
    session.run('MERGE (u:User {userId: $userId})', userId=user_id)
    print(f'Neo4j 影子节点已创建 (userId: {user_id})')
driver.close()

print()
print("=" * 50)
print("管理员用户创建成功!")
print("=" * 50)
print("用户名: admin")
print("密码: admin123")
