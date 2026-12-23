#!/usr/bin/env python3
"""
【演示数据脚本】生成模拟收藏数据并导入 Neo4j 数据库

收藏关系统一为：(:User {userId})-[:FAVORITES]->(:AdmissionPlan {id})
默认不执行，必须显式传入 --with-demo-favorites：
  python scripts/generate_favorites.py --with-demo-favorites

环境变量：NEO4J_URI、NEO4J_USER、NEO4J_PASSWORD
"""
import argparse
import os
import random
import sys

NEO4J_URI = os.environ.get("NEO4J_URI", "bolt://localhost:7687")
NEO4J_USER = os.environ.get("NEO4J_USER", "neo4j")
NEO4J_PASSWORD = os.environ.get("NEO4J_PASSWORD", "")


def import_favorite_data():
    """随机挑选招生计划生成演示收藏关系"""
    from neo4j import GraphDatabase
    driver = GraphDatabase.driver(NEO4J_URI, auth=(NEO4J_USER, NEO4J_PASSWORD))

    try:
        with driver.session() as session:
            result = session.run("""
                MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)
                RETURN ap.id AS planId, u.name AS schoolName
                ORDER BY u.name, ap.id
                LIMIT 120
            """)
            plans = [(r["planId"], r["schoolName"]) for r in result]
            print(f"找到 {len(plans)} 个招生计划用于演示收藏")

            random.seed(42)
            records = []
            for plan_id, _ in plans:
                for _ in range(random.randint(1, 30)):
                    records.append((plan_id, random.randint(1, 100)))

            print(f"生成 {len(records)} 条收藏记录（User-[:FAVORITES]->AdmissionPlan）")

            for i, (plan_id, user_id) in enumerate(records):
                session.run("""
                    MERGE (us:User {userId: $userId})
                    MATCH (ap:AdmissionPlan {id: $planId})
                    MERGE (us)-[f:FAVORITES]->(ap)
                    ON CREATE SET f.createdAt = datetime()
                """, planId=plan_id, userId=user_id)

                if (i + 1) % 500 == 0:
                    print(f"  已导入 {i + 1}/{len(records)} 条...")

            print("收藏数据导入完成!")
    finally:
        driver.close()


def verify_data():
    """验证收藏数据并输出院校收藏榜"""
    from neo4j import GraphDatabase
    driver = GraphDatabase.driver(NEO4J_URI, auth=(NEO4J_USER, NEO4J_PASSWORD))
    try:
        with driver.session() as session:
            result = session.run("""
                MATCH (u:University)-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)<-[r:FAVORITES]-()
                RETURN u.name AS schoolName, count(DISTINCT r) AS favoriteCount
                ORDER BY favoriteCount DESC
                LIMIT 10
            """)
            print("\n=== 院校收藏榜 TOP 10 ===")
            for i, r in enumerate(result):
                print(f"  {i + 1}. {r['schoolName']}: {r['favoriteCount']} 收藏")

            total = session.run("MATCH ()-[r:FAVORITES]->() RETURN count(r) AS total").single()["total"]
            print(f"\n总计: {total} 条收藏记录")
    finally:
        driver.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="演示用：生成随机收藏数据")
    parser.add_argument("--with-demo-favorites", action="store_true",
                        help="确认生成随机演示收藏（不传则直接退出）")
    args = parser.parse_args()
    if not args.with_demo_favorites:
        print("未指定 --with-demo-favorites，跳过演示收藏生成。")
        sys.exit(0)

    print("=" * 50)
    print("模拟收藏数据生成工具（演示用）")
    print("=" * 50)

    import_favorite_data()
    verify_data()
