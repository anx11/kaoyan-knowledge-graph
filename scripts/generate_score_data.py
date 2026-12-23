"""
【演示数据脚本】生成模拟历年分数线数据并导入 Neo4j 数据库
直接为 AdmissionPlan 节点添加 score2023, score2024, score2025 属性

默认不执行，必须显式传入 --with-demo-scores：
  python scripts/generate_score_data.py --with-demo-scores
"""
import argparse
import os
import random
import sys

# Neo4j 连接配置
NEO4J_URI = os.environ.get("NEO4J_URI", "bolt://localhost:7687")
NEO4J_USER = os.environ.get("NEO4J_USER", "neo4j")
NEO4J_PASSWORD = os.environ.get("NEO4J_PASSWORD", "")

def get_random_score(base_score):
    """根据基准分数生成随机分数"""
    return max(280, min(420, base_score + random.randint(-10, 10)))


def import_score_data(uri, user, password):
    """将模拟分数线数据导入 Neo4j - 直接设置属性"""
    from neo4j import GraphDatabase
    driver = GraphDatabase.driver(uri, auth=(user, password))
    
    with driver.session() as session:
        # 获取所有 AdmissionPlan 节点
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)-[:BELONGS_TO]->(d:Department)-[:BELONGS_TO]->(u:University)
            RETURN ap.id AS planId, ap.direction AS direction, m.name AS majorName, u.name AS schoolName
            LIMIT 200
        """)
        plans = list(result)
        print(f"找到 {len(plans)} 个 AdmissionPlan 节点")
        
        # 为每个计划生成历年分数
        updated = 0
        for plan in plans:
            school = plan["schoolName"]
            major = plan["majorName"]
            direction = plan["direction"] or "不区分方向"
            plan_id = plan["planId"]
            
            # 根据学校和专业确定基准分数
            base_score = 350  # 默认基准分数
            
            # 985/211 学校提高分数
            if school in ["北京大学", "清华大学", "复旦大学", "上海交通大学", "浙江大学", "南京大学"]:
                base_score = 380
            elif "大学" in school and any(x in school for x in ["北京", "南京", "武汉", "西安", "哈尔滨", "成都"]):
                base_score = 360
            elif "大学" in school:
                base_score = 340
            
            # 计算机相关专业提高分数
            if any(x in major for x in ["计算机", "软件", "人工智能", "数据科学", "网络"]):
                base_score += 15
            
            # 生成三年分数
            score_2023 = get_random_score(base_score - 5)
            score_2024 = get_random_score(base_score)
            score_2025 = get_random_score(base_score + 5)
            
            # 更新 AdmissionPlan 节点
            session.run("""
                MATCH (ap:AdmissionPlan {id: $planId})
                SET ap.score2023 = $score2023,
                    ap.score2024 = $score2024,
                    ap.score2025 = $score2025
            """, planId=plan_id, score2023=score_2023, score2024=score_2024, score2025=score_2025)
            
            updated += 1
            if updated % 20 == 0:
                print(f"已更新 {updated} 条数据...")
        
        print(f"\n总共更新了 {updated} 条分数线数据")
    
    driver.close()


def verify_data(uri, user, password):
    """验证导入的数据"""
    from neo4j import GraphDatabase
    driver = GraphDatabase.driver(uri, auth=(user, password))
    
    with driver.session() as session:
        # 检查有分数的 AdmissionPlan
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)-[:BELONGS_TO]->(d:Department)-[:BELONGS_TO]->(u:University)
            WHERE ap.score2023 IS NOT NULL OR ap.score2024 IS NOT NULL OR ap.score2025 IS NOT NULL
            RETURN u.name AS school, m.name AS major, ap.direction AS direction, 
                   ap.score2023 AS s2023, ap.score2024 AS s2024, ap.score2025 AS s2025
            LIMIT 20
        """)
        print("\n=== 已添加分数线的专业 ===")
        count = 0
        for record in result:
            count += 1
            scores = []
            if record["s2023"]: scores.append(f"2023:{record['s2023']}")
            if record["s2024"]: scores.append(f"2024:{record['s2024']}")
            if record["s2025"]: scores.append(f"2025:{record['s2025']}")
            print(f"  {count}. {record['school']} - {record['major']} ({record['direction']})")
            print(f"     分数线: {', '.join(scores)}")
        
        # 统计有分数的学校数量
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)-[:BELONGS_TO]->(d:Department)-[:BELONGS_TO]->(u:University)
            WHERE ap.score2023 IS NOT NULL
            RETURN count(DISTINCT u) AS schoolCount, count(ap) AS planCount
        """)
        record = result.single()
        print(f"\n共有 {record['schoolCount']} 所学校的 {record['planCount']} 个专业有历年分数线数据")
    
    driver.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="演示用：生成随机历年分数线并写入 AdmissionPlan")
    parser.add_argument("--with-demo-scores", action="store_true",
                        help="确认生成随机演示分数线（不传则直接退出）")
    args = parser.parse_args()
    if not args.with_demo_scores:
        print("未指定 --with-demo-scores，跳过演示分数线生成。")
        sys.exit(0)

    print("=" * 60)
    print("考研历年分数线演示数据生成与导入工具")
    print("=" * 60)
    print()

    import_score_data(NEO4J_URI, NEO4J_USER, NEO4J_PASSWORD)
    verify_data(NEO4J_URI, NEO4J_USER, NEO4J_PASSWORD)
