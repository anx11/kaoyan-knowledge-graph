#!/usr/bin/env python3
"""
Neo4j 图数据统一导入/校验脚本（纯 Neo4j 方案）

流程：
1. 将 yzw_shuju/csv/ 下的节点/关系 CSV 去掉 BOM 后复制到 Neo4j 的 import 目录
2. 创建唯一约束（与后端 Neo4jSchemaConfig 保持一致）
3. 执行 yzw_shuju/csv/import_cypher.cql 中的 LOAD CSV 语句
4. 统计节点/关系数量，检查重复键与孤立节点

示例：
  python scripts/import_yzw_data.py --import-dir "C:/neo4j/import"
  python scripts/import_yzw_data.py --import-dir "C:/neo4j/import" --with-demo-scores
  python scripts/import_yzw_data.py --check-only

环境变量：NEO4J_URI（默认 bolt://localhost:7687）、NEO4J_USER、NEO4J_PASSWORD
"""
import argparse
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CSV_DIR = ROOT / "yzw_shuju" / "csv"
CQL_FILE = CSV_DIR / "import_cypher.cql"

REQUIRED_CSV = [
    "nodes_province.csv",
    "nodes_university.csv",
    "nodes_department.csv",
    "nodes_major.csv",
    "nodes_examsubject.csv",
    "nodes_admissionplan.csv",
    "edges_located_in.csv",
    "edges_has_department.csv",
    "edges_offers.csv",
    "edges_for_major.csv",
    "edges_subject_1.csv",
    "edges_subject_2.csv",
    "edges_subject_3.csv",
    "edges_subject_4.csv",
]

CONSTRAINTS = [
    "CREATE CONSTRAINT province_name_unique IF NOT EXISTS FOR (n:Province) REQUIRE n.name IS UNIQUE",
    "CREATE CONSTRAINT university_name_unique IF NOT EXISTS FOR (n:University) REQUIRE n.name IS UNIQUE",
    "CREATE CONSTRAINT department_uni_dept_id_unique IF NOT EXISTS FOR (n:Department) REQUIRE n.uni_dept_id IS UNIQUE",
    "CREATE CONSTRAINT major_code_unique IF NOT EXISTS FOR (n:Major) REQUIRE n.code IS UNIQUE",
    "CREATE CONSTRAINT exam_subject_name_unique IF NOT EXISTS FOR (n:ExamSubject) REQUIRE n.name IS UNIQUE",
    "CREATE CONSTRAINT admission_plan_id_unique IF NOT EXISTS FOR (n:AdmissionPlan) REQUIRE n.id IS UNIQUE",
    "CREATE CONSTRAINT user_user_id_unique IF NOT EXISTS FOR (n:User) REQUIRE n.userId IS UNIQUE",
]

NODE_KEYS = [
    ("Province", "name"),
    ("University", "name"),
    ("Department", "uni_dept_id"),
    ("Major", "code"),
    ("ExamSubject", "name"),
    ("AdmissionPlan", "id"),
    ("User", "userId"),
]

REL_TYPES = [
    "LOCATED_IN",
    "HAS_DEPARTMENT",
    "OFFERS",
    "FOR_MAJOR",
    "SUBJECT_1",
    "SUBJECT_2",
    "SUBJECT_3",
    "SUBJECT_4",
    "FAVORITES",
    "RATED",
]


def split_statements(text):
    """按分号拆分 Cypher 语句，忽略 // 注释行，保留字符串和反引号中的分号。"""
    lines = []
    for line in text.splitlines():
        if line.strip().startswith("//"):
            continue
        lines.append(line)
    cleaned = "\n".join(lines)

    statements = []
    buf = []
    quote = None
    for ch in cleaned:
        if quote:
            buf.append(ch)
            if ch == quote:
                quote = None
        elif ch in ("'", '"', "`"):
            quote = ch
            buf.append(ch)
        elif ch == ";":
            stmt = "".join(buf).strip()
            if stmt:
                statements.append(stmt)
            buf = []
        else:
            buf.append(ch)
    tail = "".join(buf).strip()
    if tail:
        statements.append(tail)
    return statements


def copy_csv_without_bom(target_dir):
    if not target_dir.is_dir():
        raise SystemExit(f"Neo4j import 目录不存在: {target_dir}")
    missing = [name for name in REQUIRED_CSV if not (CSV_DIR / name).is_file()]
    if missing:
        raise SystemExit("缺少拆分 CSV 文件，请先执行 python yzw_shuju/csv/generate_csv.py：\n  " + "\n  ".join(missing))

    for name in REQUIRED_CSV:
        data = (CSV_DIR / name).read_bytes()
        if data.startswith(b"\xef\xbb\xbf"):
            data = data[3:]
        (target_dir / name).write_bytes(data)
    print(f"[1/4] 已复制 {len(REQUIRED_CSV)} 个 CSV 到 {target_dir}（已去除 UTF-8 BOM）")


def get_driver():
    from neo4j import GraphDatabase

    uri = os.environ.get("NEO4J_URI", "bolt://localhost:7687")
    user = os.environ.get("NEO4J_USER", "neo4j")
    password = os.environ.get("NEO4J_PASSWORD", "")
    if not password:
        raise SystemExit("未设置 NEO4J_PASSWORD 环境变量，无法连接 Neo4j")
    return GraphDatabase.driver(uri, auth=(user, password))


def ensure_constraints(session):
    for statement in CONSTRAINTS:
        session.run(statement).consume()
    print(f"[2/4] 已检查/创建 {len(CONSTRAINTS)} 项唯一约束")


def execute_import(session):
    if not CQL_FILE.is_file():
        raise SystemExit(f"未找到导入脚本: {CQL_FILE}")
    statements = split_statements(CQL_FILE.read_text(encoding="utf-8"))
    for idx, statement in enumerate(statements, 1):
        result = session.run(statement)
        summary = result.consume()
        counters = summary.counters
        print(f"      - 语句 {idx}/{len(statements)} 完成，"
              f"nodesCreated={counters.nodes_created}, relationshipsCreated={counters.relationships_created}")
    print(f"[3/4] 已执行 {len(statements)} 条导入语句")


def count(session, cypher, params=None):
    record = session.run(cypher, params or {}).single()
    return record[0] if record else 0


def verify_graph(session):
    print("[4/4] 开始校验节点、关系、重复键和孤立节点")
    print("---- 节点数量 ----")
    for label, _ in NODE_KEYS:
        cnt = count(session, f"MATCH (n:{label}) RETURN count(n)")
        print(f"  {label}: {cnt}")

    print("---- 关系数量 ----")
    for rel in REL_TYPES:
        cnt = count(session, f"MATCH ()-[r:{rel}]->() RETURN count(r)")
        print(f"  {rel}: {cnt}")

    problems = []
    for label, key in NODE_KEYS:
        missing = count(session, f"MATCH (n:{label}) WHERE n.{key} IS NULL OR trim(toString(n.{key})) = '' RETURN count(n)")
        duplicate = count(
            session,
            f"MATCH (n:{label}) WITH n.{key} AS k, count(*) AS c WHERE k IS NOT NULL AND c > 1 RETURN count(*)",
        )
        if missing:
            problems.append(f"{label}.{key} 存在 {missing} 个缺失值")
        if duplicate:
            problems.append(f"{label}.{key} 存在 {duplicate} 组重复键")

    orphan_checks = [
        ("Department 未挂到 University", "MATCH (d:Department) WHERE NOT (:University)-[:HAS_DEPARTMENT]->(d) RETURN count(d)"),
        ("AdmissionPlan 未挂到 Department", "MATCH (ap:AdmissionPlan) WHERE NOT (:Department)-[:OFFERS]->(ap) RETURN count(ap)"),
        ("AdmissionPlan 未关联 Major", "MATCH (ap:AdmissionPlan) WHERE NOT (ap)-[:FOR_MAJOR]->(:Major) RETURN count(ap)"),
        ("Major 未被任何 AdmissionPlan 关联", "MATCH (m:Major) WHERE NOT (:AdmissionPlan)-[:FOR_MAJOR]->(m) RETURN count(m)"),
    ]
    for title, cypher in orphan_checks:
        cnt = count(session, cypher)
        if cnt:
            problems.append(f"{title}: {cnt} 个")

    if problems:
        print("校验发现问题：")
        for item in problems:
            print("  -", item)
        return False

    print("校验通过：无重复键、无缺失主键、无孤立节点")
    return True


def main():
    parser = argparse.ArgumentParser(description="Neo4j 考研图数据导入与校验")
    parser.add_argument("--import-dir", default=os.environ.get("NEO4J_IMPORT_DIR", ""),
                        help="Neo4j 的 import 目录（或设置 NEO4J_IMPORT_DIR）")
    parser.add_argument("--check-only", action="store_true", help="只做校验，不复制 CSV、不执行导入")
    parser.add_argument("--with-demo-scores", action="store_true",
                        help="导入后显式生成随机演示分数线（仅用于演示）")
    args = parser.parse_args()

    driver = get_driver()
    ok = False
    try:
        with driver.session() as session:
            if not args.check_only:
                if not args.import_dir:
                    raise SystemExit("请通过 --import-dir 或环境变量 NEO4J_IMPORT_DIR 指定 Neo4j 的 import 目录")
                copy_csv_without_bom(Path(args.import_dir).expanduser().resolve())
                ensure_constraints(session)
                execute_import(session)
            ok = verify_graph(session)
    finally:
        driver.close()

    if not ok:
        sys.exit(1)

    if args.with_demo_scores and not args.check_only:
        script = ROOT / "scripts" / "generate_score_data.py"
        if not script.is_file():
            raise SystemExit(f"未找到演示分数脚本: {script}")
        print("\n=== 显式生成演示分数线（随机数据，仅用于演示） ===")
        completed = subprocess.run([sys.executable, str(script), "--with-demo-scores"])
        if completed.returncode != 0:
            sys.exit(completed.returncode)


if __name__ == "__main__":
    main()
