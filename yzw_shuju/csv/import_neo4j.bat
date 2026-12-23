@echo off
chcp 65001 >nul
echo ======================================================
echo  Neo4j 原生导入工具 (neo4j-admin import) 命令脚本
echo  数据目录: D:\Code\yzw_shuju\csv\
echo ======================================================
echo.
echo  !!!!! 重要 !!!!!
echo  执行前请先停止 Neo4j 服务: neo4j stop
echo  若数据库已存在，请先删除数据目录下的内容！
echo.
pause

set "CSV_DIR=D:\Code\yzw_shuju\csv"
set "NEO4J_HOME=C:\YourPath\to\Neo4j"

echo [1/9] 导入 Province 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_province.csv" --database=neo4j --force

echo [2/9] 导入 University 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_university.csv" --database=neo4j --force

echo [3/9] 导入 Department 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_department.csv" --database=neo4j --force

echo [4/9] 导入 Major 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_major.csv" --database=neo4j --force

echo [5/9] 导入 ExamSubject 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_examsubject.csv" --database=neo4j --force

echo [6/9] 导入 AdmissionPlan 节点...
"%NEO4J_HOME%\bin\neo4j-admin" import --nodes="%CSV_DIR%\nodes_admissionplan.csv" --database=neo4j --force

echo [7/9] 导入关系（阶段1：OFFERS, FOR_MAJOR, SUBJECT_1~4）...
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_offers.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_for_major.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_subject_1.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_subject_2.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_subject_3.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_subject_4.csv" --database=neo4j --force

echo [8/9] 导入关系（阶段2：LOCATED_IN, HAS_DEPARTMENT）...
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_located_in.csv" --database=neo4j --force
"%NEO4J_HOME%\bin\neo4j-admin" import --relationships="%CSV_DIR%\edges_has_department.csv" --database=neo4j --force

echo [9/9] 全部导入完成！
echo.
echo 请修改 NEO4J_HOME 路径为你的实际安装路径，然后执行本脚本。
echo 启动 Neo4j: neo4j start
pause