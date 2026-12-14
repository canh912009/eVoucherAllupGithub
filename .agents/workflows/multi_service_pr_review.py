"""
Dynamic Workflow (run_workflow): Review song song theo 3 goc nhin chuyen mon cho PR/diff da service.

Cach dung (yeu cau Antigravity chay bang run_workflow):
  ScriptPath: d:/githubCanh/eVoucherAllupGithub/.agents/workflows/multi_service_pr_review.py
  Args: {
    "changed_files": ["evoucher-api/src/...", "cms-ui/src/..."],
    "context": "Mo ta ngan gon ve tinh nang/bugfix dang review"
  }
"""

changed_files = args.get("changed_files", [])
context = args.get("context", "Review thay doi trong eVoucherAllupGithub")

if not changed_files:
    raise ValueError("Thieu danh sach `changed_files` trong Args.")

review_angles = [
    (
        "Security Reviewer",
        "Kiem tra Spring Security/auth/role, lo secret/token/log nhay cam, "
        "SQL/JPQL injection, validation (javax.validation / yup), va xac thuc webhook/callback.",
    ),
    (
        "Performance & Concurrency Reviewer",
        "Kiem tra N+1 JPA query, index MariaDB, distributed lock Redisson khi redeem/publish voucher, "
        "RabbitMQ ack/retry/DLQ, memory leak va re-render thua tren React/Next.js.",
    ),
    (
        "Contract & Compatibility Reviewer",
        "Kiem tra breaking change o DTO/JSON/enum/URL giua admin-api, evoucher-api, "
        "publish-service voi cms-ui, frontend-ui, pos-api, external-service-api va K8s config.",
    ),
]

finding_schema = {
    "type": "object",
    "properties": {
        "angle": {"type": "string"},
        "critical_issues": {"type": "array", "items": {"type": "string"}},
        "warnings": {"type": "array", "items": {"type": "string"}},
        "passed_checks": {"type": "array", "items": {"type": "string"}},
    },
    "required": ["angle", "critical_issues", "warnings", "passed_checks"],
}

phase("1. Review song song theo 3 goc do")
reviews = await parallel(
    review_angles,
    lambda item: agent(
        prompt=(
            f"Vai tro: {item[0]}.\n"
            f"Boi canh thay doi: {context}\n"
            f"Tieu chi kiem tra: {item[1]}\n"
            f"Danh sach file thay doi: {changed_files}\n\n"
            "Hay doc cac file lien quan va chi bao cao van de thuc su co can cu "
            "(kem duong dan file va ten class/ham). Tra ve JSON theo schema, tieng Viet."
        ),
        schema=finding_schema,
        role=item[0],
        model="flash",
    ),
)

for r in reviews:
    log(
        f"[{r['angle']}] critical={len(r['critical_issues'])} | "
        f"warnings={len(r['warnings'])}"
    )

phase("2. Tong hop bao cao review cuoi cung")
summary = await agent(
    prompt=(
        f"Tong hop ket qua review tu 3 chuyen gia cho: {context}\n"
        f"Du lieu:\n{reviews}\n\n"
        "Hay xuat bao cao review ngan gon bang tieng Viet gom:\n"
        "- Muc do san sang merge (Ready / Needs Changes / Blocked)\n"
        "- Danh sach loi Critical can sua ngay (da loai bo trung lap)\n"
        "- Danh sach Warning nen cai thien\n"
        "- Go y test bo sung truoc khi merge."
    ),
    schema={"type": "string"},
    role="Review Consolidator",
    model="inherit",
)

print(summary)
