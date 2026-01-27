<h1 align="center">Canvas Day</h1>

<p align="center">
  AI Drawing Diary · Planner 
</p>

<p align="center">
  평범한 하루(Day)를 하나의 작품(Canvas)으로 기록하는 AI 그림 일기 플랫폼  
</p>

---

## 1. 앱 소개 — Canvas Day란?

Canvas Day(캔버스 데이)는  
> “평범한 하루(Day)라는 캔버스(Canvas) 위에,  
> AI가 예술적인 기록을 덧입혀 완성하는 특별한 그림 일기 플랫폼”입니다.

단순한 텍스트 기록을 넘어,  
사용자의 하루를 AI 이미지 + 공감 코멘트 + 기록 데이터로 시각화하여  
하루를 하나의 작품(Artwork)으로 완성하는 것을 목표로 합니다.

- 매일 일기를 쓰는 것은 번거롭고 다시 읽을 때 시각적 즐거움이 부족하거나 기록하는게 의무가 되어 지루하다는 점에서 시작되었습니다. 
- Canvas Day는 사용자의 글을 AI가 분석하고 이미지(그림 일기) 생성함과 동시에 감정 분석 기반으로 공감 코멘트를 남겨주어 지루한 행위가 아닌 감성 창작 경험이 되도록 하였습니다.
---

## 2. 핵심 기능 (Key Features)

### 1) TODO LIST (Planner)

카테고리 시스템
- 업무 / 공부 / 운동 등 카테고리 분류
- 색상 기반 시각적 직관성 제공

캘린더 연동
- 일정이 있는 날짜에 Dot 표시
- 한 달 스케줄 구조를 한눈에 파악 가능

진행률 시각화
- 완료 항목 체크 시 자동 시각 표시 제거
- 일정 관리의 성취감 강화

---

### 2) AI 그림 일기 (Recorder)

AI 이미지 생성
- Google Gemini 기반 이미지 생성
- 텍스트 기반 하루 기록 → 세상에 하나뿐인 그림 생성
- 하루를 하나의 창작물로 시각화  

AI 공감 코멘트
- 작성된 일기를 AI가 분석  
- 감정 기반 공감·격려 메시지 생성  
- 단순 기록 앱이 아닌 정서적 안정 역할

---

## 3. 시스템 아키텍처 (Tech Stack)

### Client
- Android (Kotlin)
- Material Design
- MaterialCalendarView

### Cloud
- Firebase Authentication (Google Login)
- Firebase Firestore (데이터 저장)
- Firebase Storage (이미지 저장)

### AI
- Google Gemini API
  - 텍스트 분석
  - 이미지 생성
  - 공감 메시지 생성

---

## 4. 기술적 구조

### 데이터 흐름 구조
```markdown

User Input (Text Diary)
  ↓
Gemini Text Analysis
  ↓
Image Prompt Generation
  ↓
Gemini Image Generation
  ↓
Firebase Storage (Image Save)
  ↓
Firestore (Metadata Save)
  ↓
Android Client Rendering
```

### AI 연동 구조

1. 사용자 일기 입력  
2. 텍스트 감정 분석  
3. 이미지 생성 프롬프트 구성  
4. AI 이미지 생성  
5. AI 공감 메시지 생성  
6. 데이터 저장  
7. UI 시각화  

---

## 기술 스택 요약

| 구분 | 기술 |
|------|------|
| Language | Kotlin |
| UI | AndroidX, Material Design |
| Calendar | MaterialCalendarView |
| Auth | Firebase Auth (Google Login) |
| DB | Firebase Firestore |
| Storage | Firebase Storage |
| AI | Google Gemini |
| Image | Glide |

---

## Team

**2025 겨울방학 Guru2**  
**A팀 7조 (럭키조)**

- 서다인  
- 강민송  
- 구여빈  
- 김가연
---
# Firebase Console 접근 가능 계정
Email: guru7lucky7@gmail.com
Password: guru0126!
- Viewer로 등록해둔 계정입니다. Storage 및 Firestore Database에서 관리 중인 데이터를 확인해 보실 수 있습니다.
- https://console.firebase.google.com/u/3/project/diaryapp-6b9e1/authentication/users
---
# 정상 작동 되지 않는 경우 Guide
Github에 업로드 되어있는 파일들 경로와 일치하는지 확인할 것.

구글 로그인이 안되는 경우(로그인 뿐만 아닌 실행은 되나 정상 작동하지 않을 때도 진행)
- debug.keystore, google-services.json 파일들을 각각 다운로드하여 overwite 할 것.

코드 및 구조 상 문제가 없는데 정상 작동하지 않는 경우
- Android Studio 기준으로 Build -> Clean Project 클릭 후 Build -> Assemble Project 클릭. (기존 빌드 삭제 후 재빌드)

애뮬레이터가 검은색으로 나오거나 앱 화면이 안바뀌는 경우.
- 애뮬레이터 삭제 후 재생성 또는 
- 애뮬레이터 초기화 진행 (애뮬레이터 wipe data 클릭)
