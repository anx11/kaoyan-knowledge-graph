"""
解析 cypher/computer_majors_refined.csv，生成 Neo4j Cypher LOAD CSV 所需的分离式节点/关系 CSV 文件
默认输入：../cypher/computer_majors_refined.csv
默认输出：当前脚本所在目录（csv/）
"""
import argparse, csv, os, re
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
parser = argparse.ArgumentParser(description="生成 Neo4j 图数据拆分 CSV")
parser.add_argument("--input", default=str(BASE_DIR.parent / "cypher" / "computer_majors_refined.csv"),
                    help="原始宽表 CSV 路径")
parser.add_argument("--output", default=str(BASE_DIR),
                    help="拆分 CSV 输出目录")
args = parser.parse_args()

INPUT_FILE = Path(args.input).resolve()
OUTPUT_DIR = str(Path(args.output).resolve())
if not INPUT_FILE.is_file():
    raise SystemExit(f"输入文件不存在: {INPUT_FILE}")
os.makedirs(OUTPUT_DIR, exist_ok=True)
print(f"输入文件: {INPUT_FILE}")
print(f"输出目录: {OUTPUT_DIR}")

rows = []
with open(INPUT_FILE, mode="r", encoding="utf-8-sig") as f:
    reader = csv.DictReader(f)
    for row in reader:
        rows.append(row)

print(f"共读取 {len(rows)} 条记录，开始解析...")

# 数据容器
provinces = {}      # name -> name
universities = {}   # name -> name
departments = {}    # uni_dept_id -> {uni_dept_id, name, university_name}
majors = {}         # code -> {code, name, degreeType}
exam_subjects = {}  # name -> name
admission_plans = {} # id -> {全部字段}

# 关系集合
edges_located_in = set()
edges_has_department = set()
edges_offers = set()
edges_for_major = set()
edges_subject_1 = set()
edges_subject_2 = set()
edges_subject_3 = set()
edges_subject_4 = set()

def parse_admission_count(raw):
    if not raw:
        return ""
    m = re.search(r"专业[：:]\s*(\d+)", raw)
    if m:
        return m.group(1)
    if re.match(r"^\d+$", raw.strip()):
        return raw.strip()
    return ""

for row in rows:
    plan_id     = row["id"].strip()
    uni_name    = row["学校名称"].strip()
    province    = row["省份"].strip()
    major_code  = row["专业代码"].strip()
    major_name  = row["专业名称"].strip()
    degree_type = row["学位类型"].strip()
    exam_mode   = row["考试方式"].strip()
    dept_name   = row["院系"].strip()
    dept_id     = f"{uni_name}_{dept_name}"
    study_mode  = row["学习模式"].strip()
    direction   = row["研究方向"].strip()
    soldier     = row["退役大学生士兵专项计划"].strip()
    minority    = row["少数民族高层次骨干计划"].strip()
    tutor       = row["导师"].strip() if row["导师"] else ""
    count_raw   = row["拟招生人数"].strip()
    s1 = row["考试科目1"].strip()
    s2 = row["考试科目2"].strip()
    s3 = row["考试科目3"].strip()
    s4 = row["考试科目4"].strip()

    admission_count = parse_admission_count(count_raw)

    # 节点
    provinces[province]   = province
    universities[uni_name] = uni_name
    departments[dept_id]  = {"uni_dept_id": dept_id, "name": dept_name, "university_name": uni_name}
    majors[major_code]   = {"code": major_code, "name": major_name, "degreeType": degree_type}
    if s1: exam_subjects[s1] = s1
    if s2: exam_subjects[s2] = s2
    if s3: exam_subjects[s3] = s3
    if s4: exam_subjects[s4] = s4
    admission_plans[plan_id] = {
        "id": plan_id, "direction": direction, "studyMode": study_mode,
        "examMode": exam_mode, "admissionCount": admission_count,
        "tutor": tutor, "soldierPlan": soldier, "minorityPlan": minority,
        "dept_id": dept_id, "major_code": major_code,
        "subject_1": s1, "subject_2": s2, "subject_3": s3, "subject_4": s4,
    }

    # 关系
    edges_located_in.add((uni_name, province))
    edges_has_department.add((uni_name, dept_id))
    edges_offers.add((dept_id, plan_id))
    edges_for_major.add((plan_id, major_code))
    if s1: edges_subject_1.add((plan_id, s1))
    if s2: edges_subject_2.add((plan_id, s2))
    if s3: edges_subject_3.add((plan_id, s3))
    if s4: edges_subject_4.add((plan_id, s4))

def write_csv(filepath, headers, data_rows):
    with open(filepath, mode="w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=headers)
        writer.writeheader()
        writer.writerows(data_rows)
    print(f"  写入 {filepath}  ({len(data_rows)} 行)")

def write_edges_csv(filepath, edge_set, start_key, end_key, rel_type, lookup):
    rows_out = []
    for (s, e) in sorted(edge_set):
        s_node = lookup[0].get(s)
        e_node = lookup[1].get(e)
        if s_node is None or e_node is None:
            continue
        rows_out.append({":START_ID": s, ":END_ID": e, ":TYPE": rel_type})
    write_csv(filepath, [":START_ID", ":END_ID", ":TYPE"], rows_out)

print("\n=== 生成节点 CSV ===")

write_csv(os.path.join(OUTPUT_DIR, "nodes_province.csv"),
    ["_id", "name"],
    [{"_id": v, "name": v} for v in sorted(provinces.values())])

write_csv(os.path.join(OUTPUT_DIR, "nodes_university.csv"),
    ["_id", "name"],
    [{"_id": v, "name": v} for v in sorted(universities.values())])

write_csv(os.path.join(OUTPUT_DIR, "nodes_department.csv"),
    ["_id", "uni_dept_id", "name"],
    [{"_id": v["uni_dept_id"], "uni_dept_id": v["uni_dept_id"], "name": v["name"]}
     for v in departments.values()])

write_csv(os.path.join(OUTPUT_DIR, "nodes_major.csv"),
    ["_id", "code", "name", "degreeType"],
    [{"_id": v["code"], "code": v["code"], "name": v["name"], "degreeType": v["degreeType"]}
     for v in majors.values()])

write_csv(os.path.join(OUTPUT_DIR, "nodes_examsubject.csv"),
    ["_id", "name"],
    [{"_id": v, "name": v} for v in sorted(exam_subjects.values())])

write_csv(os.path.join(OUTPUT_DIR, "nodes_admissionplan.csv"),
    ["_id", "planId", "direction", "studyMode", "examMode", "admissionCount", "tutor", "soldierPlan", "minorityPlan"],
    [
        {"_id": v["id"], "planId": v["id"], "direction": v["direction"],
         "studyMode": v["studyMode"], "examMode": v["examMode"],
         "admissionCount": v["admissionCount"], "tutor": v["tutor"],
         "soldierPlan": v["soldierPlan"], "minorityPlan": v["minorityPlan"]}
        for v in admission_plans.values()
    ])

print("\n=== 生成关系 CSV ===")

write_edges_csv(os.path.join(OUTPUT_DIR, "edges_located_in.csv"),
    edges_located_in, None, None, "LOCATED_IN", [universities, provinces])

write_edges_csv(os.path.join(OUTPUT_DIR, "edges_has_department.csv"),
    edges_has_department, None, None, "HAS_DEPARTMENT", [universities, departments])

write_edges_csv(os.path.join(OUTPUT_DIR, "edges_offers.csv"),
    edges_offers, None, None, "OFFERS", [departments, admission_plans])

write_edges_csv(os.path.join(OUTPUT_DIR, "edges_for_major.csv"),
    edges_for_major, None, None, "FOR_MAJOR", [admission_plans, majors])

for fname, edge_set, rel_type in [
    ("edges_subject_1.csv", edges_subject_1, "SUBJECT_1"),
    ("edges_subject_2.csv", edges_subject_2, "SUBJECT_2"),
    ("edges_subject_3.csv", edges_subject_3, "SUBJECT_3"),
    ("edges_subject_4.csv", edges_subject_4, "SUBJECT_4"),
]:
    rows_out = [ {":START_ID": s, ":END_ID": e, ":TYPE": rel_type}
                for (s, e) in sorted(edge_set) if s in admission_plans and e in exam_subjects]
    write_csv(os.path.join(OUTPUT_DIR, fname), [":START_ID", ":END_ID", ":TYPE"], rows_out)

print("\n=== 统计汇总 ===")
print(f"  Province: {len(provinces)} | University: {len(universities)} | Department: {len(departments)}")
print(f"  Major: {len(majors)} | ExamSubject: {len(exam_subjects)} | AdmissionPlan: {len(admission_plans)}")
print(f"  节点合计: {len(provinces)+len(universities)+len(departments)+len(majors)+len(exam_subjects)+len(admission_plans)}")
print(f"  LOCATED_IN: {len(edges_located_in)} | HAS_DEPARTMENT: {len(edges_has_department)}")
print(f"  OFFERS: {len(edges_offers)} | FOR_MAJOR: {len(edges_for_major)}")
print(f"  SUBJECT_1: {len(edges_subject_1)} | SUBJECT_2: {len(edges_subject_2)}")
print(f"  SUBJECT_3: {len(edges_subject_3)} | SUBJECT_4: {len(edges_subject_4)}")
print(f"\n全部 CSV 已保存到: {OUTPUT_DIR}")