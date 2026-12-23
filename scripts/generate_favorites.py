"""
生成模拟收藏数据并导入 Neo4j 数据库
"""
import os
from neo4j import GraphDatabase

NEO4J_URI = os.environ.get("NEO4J_URI", "bolt://localhost:7687")
NEO4J_USER = os.environ.get("NEO4J_USER", "neo4j")
NEO4J_PASSWORD = os.environ.get("NEO4J_PASSWORD", "")

def import_favorite_data():
    """生成模拟收藏数据"""
    driver = GraphDatabase.driver(NEO4J_URI, auth=(NEO4J_USER, NEO4J_PASSWORD))
    
    with driver.session() as session:
        # 获取所有院校
        result = session.run("MATCH (u:University) RETURN u.name AS name, u.code AS code LIMIT 100")
        schools = [(r["name"], r["code"]) for r in result]
        print(f"找到 {len(schools)} 所院校")
        
        # 模拟用户收藏数据 - 按热度分配收藏数
        import random
        random.seed(42)  # 保证结果可复现
        
        # 热门学校收藏数较高
        hot_schools = schools[:20]  # 前20所为热门学校
        other_schools = schools[20:]  # 其余学校
        
        favorite_records = []
        
        # 热门学校收藏数 50-200
        for school, code in hot_schools:
            count = random.randint(50, 200)
            for i in range(count):
                user_id = random.randint(1, 500)
                favorite_records.append((school, user_id))
        
        # 普通学校收藏数 5-50
        for school, code in other_schools[:50]:
            count = random.randint(5, 50)
            for i in range(count):
                user_id = random.randint(1, 500)
                favorite_records.append((school, user_id))
        
        print(f"生成 {len(favorite_records)} 条收藏记录")
        
        # 导入数据
        for i, (school, user_id) in enumerate(favorite_records):
            session.run("""
                MATCH (u:University {name: $schoolName})
                MERGE (us:User {id: $userId})
                MERGE (us)-[:COLLECTED {timestamp: timestamp()}]->(u)
            """, schoolName=school, userId=user_id)
            
            if (i + 1) % 100 == 0:
                print(f"  已导入 {i+1}/{len(favorite_records)} 条...")
        
        print("收藏数据导入完成!")
    
    driver.close()

def verify_data():
    """验证数据"""
    driver = GraphDatabase.driver(NEO4J_URI, auth=(NEO4J_USER, NEO4J_PASSWORD))
    
    with driver.session() as session:
        result = session.run("""
            MATCH (u:University)<-[r:COLLECTED]-()
            WITH u.name AS schoolName, count(r) AS favoriteCount
            RETURN schoolName, favoriteCount
            ORDER BY favoriteCount DESC
            LIMIT 10
        """)
        print("\n=== 院校收藏榜 TOP 10 ===")
        for i, r in enumerate(result):
            print(f"  {i+1}. {r['schoolName']}: {r['favoriteCount']} 收藏")
        
        result = session.run("MATCH ()-[r:COLLECTED]->() RETURN count(r) AS total")
        total = result.single()["total"]
        print(f"\n总计: {total} 条收藏记录")
    
    driver.close()


if __name__ == "__main__":
    print("=" * 50)
    print("模拟收藏数据生成工具")
    print("=" * 50)
    
    import_favorite_data()
    verify_data()
