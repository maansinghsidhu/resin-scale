# 개인정보 처리방침 — ResinScale (Korean)

**시행일:** 2026년 12월 28일  
**개발자:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**애플리케이션:** ResinScale (`com.northfield.resinscale`)

## 1. 오프라인 우선 아키텍처
ResinScale은 모든 에폭시 볼륨 계산, 화학량론적 Part A/B g 변환, 가사 시간 카운트다운 타이머, CSV 내보내기 및 PDF 견적 생성을 기기에서 로컬로 수행합니다. 핵심 계산기 기능에는 계정이나 인터넷 연결이 필요하지 않습니다.

## 2. 선택적 클라우드 동기화 및 인증
**스튜디오 설정**에서 Google로 로그인하기로 선택한 경우, ResinScale은 개인 사용자 ID 아래에 저장된 주조, 사용자 정의 레진 시스템, 몰드 프리셋 및 스튜디오 설정을 백업하고 동기화하기 위해 Firebase 인증(테넌트 격리) 및 Cloud Firestore를 엄격하게 사용합니다. 언제든지 로그아웃하거나 기록을 삭제할 수 있습니다.

## 3. Gemini 2.5 Flash 슬랩 보이드 사진 분석기
Pro 슬랩 보이드 분석기로 슬랩 사진을 분석하기로 명시적으로 선택한 경우, 선택한 이미지와 스케일 힌트는 치수 보이드 추정치를 반환할 목적으로만 Firebase AI Logic을 통해 Gemini 2.5 Flash로 전송됩니다. 사진은 광고나 제3자 추정에 사용되지 않습니다.

## 4. 결제 및 구독
인앱 구독 및 평생 잠금 해제는 Google Play 결제를 통해 안전하게 처리됩니다. ResinScale은 결제 카드 번호를 수집하거나 저장하지 않습니다.

## 5. 연락처
개인정보 보호 관련 질문이나 데이터 삭제 요청은 `maanindersinghsidhu@gmail.com`으로 문의하세요.
