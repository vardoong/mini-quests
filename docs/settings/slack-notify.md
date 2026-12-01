# CI Slack 알림

워크플로가 완료되면 결과를 Slack으로 전송합니다.

- `Backend CI`
- `Deploy Docs`

## 구성 파일

| 파일                                 | 역할                                       |
|--------------------------------------|--------------------------------------------|
| `.github/workflows/notify-slack.yml` | 실행 조건 확인, 소요 시간 계산, Slack 전송 |
| `.github/scripts/slack.jq`           | Slack 메시지(JSON) 생성                    |

## 알림 조건

| CI 결과     | 제목               | 색상             |
|-------------|--------------------|------------------|
| `success`   | ✅ CI 성공 ✅      | 초록 (`#2eb886`) |
| `failure`   | ❌ CI 실패 ❌      | 빨강 (`#e01e5a`) |
| `timed_out` | ⏰ CI 시간 초과 ⏰ | 빨강 (`#e01e5a`) |

그 외 결과 (`cancelled`, `skipped` 등)는 알림을 보내지 않습니다.

## 메시지 항목

- **제목**: 결과 및 저장소 이름
- **Workflow**: 워크플로 이름과 실행 번호
- **Branch**: 실행 대상 브랜치
- **Actor**: 실행을 트리거한 사용자
- **Commit message**: 커밋 메시지 첫 줄 (최대 200자)
- **Duration**: 시작 시각부터 마지막 갱신 시각까지의 시간 (계산할 수 없으면 `확인 불가`)
- **GitHub Actions**: 실행 결과 링크

## 설정 방법

1. Slack에서 Incoming Webhook URL을 발급합니다.
2. GitHub 저장소의 `Settings > Secrets and variables > Actions`에 등록합니다.
    - 이름: `SLACK_WEBHOOK_URL`
    - 값: 발급받은 Webhook URL

## 주의 사항

- `workflow_run` 워크플로는 기본 브랜치에 있어야 실행됩니다.
- checkout 시 기본 브랜치를 가져오므로, `slack.jq` 수정 사항은 기본 브랜치에 병합된 후 반영됩니다.
- `&`, `<`, `>` 문자는 `slack.jq`의 `esc` 함수로 이스케이프합니다.
- Webhook URL은 코드나 문서에 직접 작성하지 않습니다.
