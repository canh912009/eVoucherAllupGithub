"""
Dynamic Workflow (run_workflow): Phan tich tac dong da service trong eVoucherAllupGithub.

Cach dung (yeu cau Antigravity chay bang run_workflow):
  ScriptPath: d:/githubCanh/eVoucherAllupGithub/.agents/workflows/cross_service_impact.py
  Args: {
    "feature": "Mo ta tinh nang hoac thay doi can phan tich",
    "services": ["evoucher-api", "admin-api", "publish-service", "cms-ui"]
  }
"""

feature = args.get("feature", "").strip()
if not feature:
    raise ValueError("Thieu tham so `feature` trong Args.")

target_services = args.get(
    "services",
    [
        "evoucher-api",
        "admin-api",
        "publish-service",
        "cms-ui",
    ],
)

impact_schema = {
    "type": "object",
    "properties": {
        "service": {"type": "string"},
        "affected": {"type": "boolean"},
        "files_to_change": {"type": "array", "items": {"type": "string"}},
        "contract_or_schema_changes": {"type": "array", "items": {"type": "string"}},
        "risks": {"type": "array", "items": {"type": "string"}},
        "summary": {"type": "string"},
    },
    "required": [
        "service",
        "affected",
        "files_to_change",
        "contract_or_schema_changes",
        "risks",
        "summary",
    ],
}

phase("1. Khao sat song song tung service")
impacts = await parallel(
    target_services,
    lambda svc: agent(
        prompt=(
            f"Ban la ky su phu trach module `{svc}` trong monorepo eVoucherAllupGithub.\n"
            f"Yeu cau tinh nang/thay doi: {feature}\n\n"
            f"Chi DOC code trong `{svc}/` (khong sua file), sau do tra ve JSON theo schema:\n"
            "1. Module nay co bi anh huong khong (affected).\n"
            "2. Chinh xac cac file/class/component du kien can sua.\n"
            "3. Thay doi DB schema, API DTO/URL, RabbitMQ message, Redis cache hoac K8s config.\n"
            "4. Rui ro tuong thich nguoc hoac concurrency.\n"
            "5. Tom tat ngan gon bang tieng Viet."
        ),
        schema=impact_schema,
        role=f"Analyze {svc}",
        model="flash",
    ),
)

for item in impacts:
    log(
        f"[{item['service']}] affected={item['affected']} | "
        f"files={len(item['files_to_change'])} | risks={len(item['risks'])}"
    )

phase("2. Tong hop ke hoach trien khai theo thu tu phu thuoc")
plan = await agent(
    prompt=(
        f"Yeu cau: {feature}\n\n"
        f"Ket qua khao sat tung service:\n{impacts}\n\n"
        "Hay tong hop thanh ban ke hoach trien khai bang tieng Viet gom:\n"
        "1. Danh sach service bi anh huong va khong bi anh huong.\n"
        "2. Thu tu trien khai an toan (DB/Entity -> Backend API -> Async Worker -> Frontend UI -> K8s/Config).\n"
        "3. Cac API/MQ contract can chot cung truoc khi code.\n"
        "4. Checklist test tich hop & rollback plan."
    ),
    schema={"type": "string"},
    role="Lead Architect Synthesizer",
    model="inherit",
)

print(plan)
