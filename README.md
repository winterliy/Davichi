# Davichi

JDK 25 환경에서 `./gradlew clean build`를 실행하고 `build/libs/Davichi-0.1.0-SNAPSHOT.jar`를 Paper 26.3의 plugins 폴더에 넣은 후 서버를 재시작합니다. 첫 실행에는 Kotlin 표준 라이브러리 다운로드가 필요합니다.

모든 명령은 `/dv` 뒤에 입력합니다. 기본 권한은 운영자에게 있습니다. 유저는 온라인 이름으로 지정합니다.

| 권한 | 명령 |
|---|---|
| davichi.server | status, announce 메시지, time 0~23999, weather clear/rain/storm, maintenance on/off |
| davichi.users | info/heal/bring/mute/unmute 이름, kick 이름 사유, mode 이름 survival/creative/adventure/spectator |
| davichi.regions | pos1, claim 지역명, regions, remove 지역명, allow/deny 지역명 이름 |
| davichi.permissions | grant/revoke/unset 이름 권한노드, perms 이름 |

점검 시 새로 접속하는 일반 사용자를 내보냅니다. 음소거는 일반 채팅에 적용됩니다. 지역은 pos1과 claim 실행 위치 사이 직육면체입니다. 허용되지 않은 유저의 블록 설치·파괴·상호작용을 막습니다. 우회 권한은 davichi.bypass입니다. 폭발·유체 등 환경 변화에는 적용되지 않습니다.

grant는 허용, revoke는 명시적 거부, unset은 자체 설정 삭제입니다. 권한 관리자는 자신에게도 권한을 부여할 수 있으므로 신뢰하는 운영자에게만 위임하세요. 설정은 config.yml에 저장됩니다.
