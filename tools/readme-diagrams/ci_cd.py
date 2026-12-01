"""README의 CI/CD 그림(.github/readme/07-ci-cd.png)을 그린다.

준비: brew install graphviz, pip install diagrams(아이콘만 쓴다)
실행: 저장소 루트에서 python tools/readme-diagrams/ci_cd.py
"""

import subprocess
from pathlib import Path

import diagrams

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / ".github" / "readme" / "07-ci-cd.png"
ICONS = Path(diagrams.__file__).resolve().parent.parent / "resources"
FONT = "Apple SD Gothic Neo"
ICON_SIZE = 104

# 자동 배치는 설명 글자와 화살표를 겹쳐 놓아서, 모든 노드를 포인트 좌표에 고정하고 neato -n2로 그린다.
COL = [90, 430, 770, 1110, 1450, 1790]
ROW = {"top": 740, "mid": 470, "bottom": 170}

NODES = {
    "developer": ("onprem/client/user.png", ["개발자"], COL[0], ROW["mid"]),
    "checks": ("onprem/ci/github-actions.png", ["check · frontend · secret-scan", "테스트 · 빌드 · 린트 · 비밀값 검사"], COL[1], ROW["top"]),
    "repo": ("onprem/vcs/github.png", ["저장소", "PR → develop · 릴리스 → main"], COL[1], ROW["mid"]),
    "build": ("onprem/ci/github-actions.png", ["main 머지", "이미지 빌드(arm64)"], COL[2], ROW["mid"]),
    "registry": ("onprem/container/docker.png", ["GHCR", "태그 = 커밋 SHA"], COL[3], ROW["mid"]),
    "approval": ("saas/chat/discord.png", ["소유자 배포 승인", "production 환경 · 디스코드 알림"], COL[2], ROW["bottom"]),
    "oidc": ("aws/security/identity-and-access-management-iam.png", ["GitHub OIDC", "배포 역할"], COL[3], ROW["bottom"]),
    "ssm": ("aws/management/systems-manager.png", ["SSM", "Run Command"], COL[4], ROW["bottom"]),
    "server": ("aws/compute/ec2.png", ["deploy.sh", "실패하면 직전 태그로"], COL[5], ROW["bottom"]),
}

BOXES = [
    ("github", "GitHub", COL[1] - 190, ROW["mid"] - 150, COL[3] + 170, ROW["top"] + 110, "#F6F8FA", "#8A939E"),
    ("aws_ec2", "AWS EC2", COL[5] - 150, ROW["bottom"] - 150, COL[5] + 150, ROW["bottom"] + 120, "#FFF4E5", "#E8740C"),
]

# 아이콘과 설명 글자를 따로 두어 화살표가 아이콘에 붙게 한다. 세로 화살표는 설명 글자를 건너지 않도록 글자 쪽에 붙인다.
EDGES = [
    ("developer:e", "repo:w"),
    ("repo:n", "checks_text:s"),
    ("repo:e", "build:w"),
    ("build:e", "registry:w"),
    ("build_text:s", "approval:n"),
    ("approval:e", "oidc:w"),
    ("oidc:e", "ssm:w"),
    ("ssm:e", "server:w"),
]


def node(name, icon, lines, x, y):
    size = ICON_SIZE / 72
    text = "<BR/>".join(lines)
    text_height = 26 * len(lines)
    return "\n".join(
        [
            f'{name} [shape=none label="" image="{ICONS / icon}" imagescale=true fixedsize=true '
            f'width={size} height={size} pos="{x},{y}!"];',
            f'{name}_text [shape=plain label=<<FONT POINT-SIZE="19">{text}</FONT>> '
            f'pos="{x},{y - ICON_SIZE / 2 - 10 - text_height / 2}!"];',
        ]
    )


def box(name, title, x1, y1, x2, y2, fill, line):
    width, height = (x2 - x1) / 72, (y2 - y1) / 72
    return "\n".join(
        [
            f'{name} [shape=box style="rounded,filled" fillcolor="{fill}" color="{line}" penwidth=2 label="" '
            f'width={width} height={height} fixedsize=true pos="{(x1 + x2) / 2},{(y1 + y2) / 2}!"];',
            f'{name}_title [shape=plain label="{title}" fontsize=24 pos="{x1 + 16 + 6.6 * len(title)},{y2 - 26}!"];',
        ]
    )


def dot_source():
    lines = [
        "digraph cicd {",
        f'graph [bgcolor=white pad=0.4 dpi=144 splines=false outputorder=nodesfirst fontname="{FONT}"];',
        f'node [fontname="{FONT}"];',
        'edge [color="#444444" penwidth=2.2 arrowsize=0.9];',
    ]
    lines += [box(*b) for b in BOXES]
    lines += [node(name, *spec) for name, spec in NODES.items()]
    # GHCR에서 서버로 가는 점선은 오른쪽으로 갔다가 내려가도록 꺾는 점을 둔다.
    lines.append(f'bend [shape=point width=0 height=0 label="" pos="{COL[5]},{ROW["mid"]}!"];')
    lines += [f"{a} -> {b};" for a, b in EDGES]
    lines.append('registry:e -> bend [style=dashed arrowhead=none];')
    lines.append('bend -> server:n [style=dashed];')
    lines.append("}")
    return "\n".join(lines)


subprocess.run(["neato", "-n2", "-Tpng", "-o", str(OUT)], input=dot_source(), text=True, check=True)
print(OUT)
