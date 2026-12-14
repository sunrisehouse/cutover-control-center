#!/usr/bin/env bash
# 반입 파일 만들기 → export/ 폴더
#   cutover-<날짜>.bundle : git 이력 (지난 반입 이후 커밋만. 처음이거나 --full 이면 전체)
#   cutover-<날짜>.zip    : cutover 모듈 폴더만 (git 없이 폴더 교체용)
# 사용: ./make-bundle.sh          변경분만
#       ./make-bundle.sh --full   전체 (반입 쪽에서 bundle 하나를 놓쳤을 때)
# 지난 반입 시점은 태그 last-export 로 기억하고, 원격(origin)에 push 합니다.
# 그래서 다른 PC·새 clone 에서도 이어서 변경분만 만들 수 있습니다.
set -euo pipefail
cd "$(dirname "$0")"
BR=${BR:-main}   # 다른 브랜치: BR=브랜치명 ./make-bundle.sh
TAG=last-export
REMOTE=${REMOTE:-origin}   # 원격 이름

# 원격의 last-export 를 먼저 받아옴 (원격이 없거나 접속 안 되면 로컬 태그 사용)
git fetch -q -f "$REMOTE" "refs/tags/$TAG:refs/tags/$TAG" 2>/dev/null || true

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  echo "커밋하지 않은 변경이 있습니다. 반입 파일에는 커밋된 내용만 들어갑니다." >&2
fi

if [ "${1:-}" != "--full" ] && git rev-parse -q --verify "refs/tags/$TAG" >/dev/null; then
  if [ "$(git rev-parse "$TAG^{commit}")" = "$(git rev-parse "$BR")" ]; then
    echo "지난 반입($(git log -1 --format=%h $TAG)) 이후 새 커밋이 없습니다."; exit 0
  fi
  RANGE="$TAG..$BR"
else
  RANGE="$BR"
fi

mkdir -p export
STAMP=$(date +%Y%m%d-%H%M)
git bundle create "export/cutover-$STAMP.bundle" "$RANGE"
git archive --format=zip -o "export/cutover-$STAMP.zip" "$BR" cutover
echo
echo "만든 파일 (범위: $RANGE)"
ls -l "export/cutover-$STAMP".*
echo "포함된 커밋:"
if [ "$RANGE" = "$BR" ]; then git log --oneline -5 "$BR"; echo "  ..."; else git log --oneline "$RANGE"; fi
git tag -f "$TAG" "$BR" >/dev/null
if git push -q -f "$REMOTE" "refs/tags/$TAG" 2>/dev/null; then
  echo "태그 $TAG → $(git log -1 --format=%h $TAG) 를 $REMOTE 에 push 했습니다."
else
  echo "태그 $TAG 를 $REMOTE 에 push 하지 못했습니다 (로컬에만 저장). 나중에: git push -f $REMOTE refs/tags/$TAG" >&2
fi
