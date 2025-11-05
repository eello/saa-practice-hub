## 🧩 개요

**ExamTopics**에 게시된 **AWS Solutions Architect Associate (SAA)** 자격증 문제를 **한글로 번역**하고,  
사용자가 직접 문제를 풀어볼 수 있도록 만든 **문제 풀이 서비스**입니다.

## 🎯 배경

AWS SAA 자격증을 준비할 때, 실제 기출 유사 문제를 풀어보는 것은 필수적인 학습 과정입니다.  
그러나 대부분의 덤프 문제들은 영어로 되어 있으며, 일정 문제 이상은 결제를 해야 풀 수 있습니다.

특히 **ExamTopics**의 경우, 한 페이지당 10문제씩 최대 20문제까지만 무료로 풀이 가능하며,  
그 이후에는 결제가 필요합니다.  
하지만 각 문제의 고유 번호로 검색하면 전체 문제를 열람할 수 있다는 점에 착안했습니다.

이에, 문제를 반복적으로 학습할 수 있도록 퀴즈 형식의 웹 서비스를 직접 제작하였으며,  
**모든 인프라는 AWS 서비스 기반의 서버리스 구조**로 구현했습니다.  
또한 모든 문제의 **번역 및 해설은 GPT-5**의 도움을 받아 생성하였습니다.

---

## ⚙️ 주요 기능

### 🧠 문제 풀이 모드

3가지 풀이 모드를 제공합니다:

- **순서대로**: 문제 번호 순서대로 풀이
- **무작위로**: 랜덤으로 문제 출제
- **북마크 모드**: 사용자가 북마크한 문제만 선택적으로 풀이

### 💡 인터랙션 기능

- **선택지 클릭 시 정답 및 해설 표시**
- **북마크 기능**: 틀린 문제나 복습할 문제를 저장
- **키보드 단축키**
  - 선택지: `A-1`, `B-2`, `C-3`, `D-4`, `E-5`, `F-6`
  - 문제 이동: `q` (이전 문제), `e` (다음 문제)
  - 북마크 토글: `Spacebar`

### 🌐 한글/영문 문제 병행 제공

- 기본적으로 **GPT-5 번역본(한글)** 제공
- 정확성을 위해 **영문 원문 문제**도 함께 확인 가능

---

## 🧰 기술 스택

### 🖥️ 프론트엔드

- **프레임워크**: React
- **배포**: S3 + CloudFront
- **AI Agent**: Codex CLI
- **CI/CD**: GitHub Actions + EventBridge + SQS FIFO + SNS + Discord 알림

### ⚙️ 백엔드 (서버리스 구조)

- **코드 실행**: AWS Lambda
- **인증 및 사용자 관리**: Amazon Cognito
- **API 게이트웨이**: Amazon API Gateway
- **데이터베이스**: Amazon RDS (MySQL)
  - **자격 증명 관리**: Systems Manager Parameter Store
  - **DB 접근 관리**: EC2 + Systems Manager Session Manager 조합 사용

### ⚡ CI/CD

- Github Actions
- 프론트
  - Github Actions로 React 빌드
  - 빌드된 파일을 S3에 업로드
  - Cloudfront 캐시 무효화
- 문제 추가
  - Github Actions로 S3에 문제 정리 파일 업로드
  - EventBridge → SQS로 문제 정리 파싱 및 저장 Lambda 함수 트리거 이벤트 발행
  - Lambda: 파싱 및 저장 후 SNS에 저장 결과 알림
  - SNS를 소비하는 Lambda가 Discord 웹훅으로 저장 결과 메시징

### 🚀 프로젝트 구조

![Image](https://github.com/user-attachments/assets/f0116894-cd2c-4c33-8918-e8b5b7099df4)

---

## 🌐 네트워크 구성

### 🏗️ 서브넷 구성

- 기본 퍼블릭 서브넷 4개 (각 AZ별 1개)
- 프라이빗 서브넷 2개 (`ap-northeast-2a`, `ap-northeast-2b`)
- 몇몇 Lambda 함수만 퍼블릭으로 실행되며 이외의 함수와 인프라는 **프라이빗 서브넷 내에서 실행**

### 🛣️ 라우팅 테이블

- 기본 라우팅 테이블 (퍼블릭 통신용)
- 프라이빗 통신용 별도 라우팅 테이블: `private-rt`

### 🔌 VPC 엔드포인트

| 엔드포인트 ID                                                 | 용도                                                   |
| ------------------------------------------------------------- | ------------------------------------------------------ |
| **vpce-s3-gateway**                                           | Lambda → S3 사설 접근용 Gateway Endpoint               |
| **vpce-ssm-interface**                                        | Lambda → SSM Parameter Store 접근용 Interface Endpoint |
| **vpce-ec2message-interface**, **vpce-ssmmessages-interface** | EC2 + Session Manager 통신용                           |
| **vpce-sns-interface**                                        | Lambda → SNS 알림 전송용 Interface Endpoint            |

---

## 🔐 보안 그룹 설정

| 보안 그룹 이름         | 구분       | 유형         | 프로토콜 | 포트 | 대상                        |
| ---------------------- | ---------- | ------------ | -------- | ---- | --------------------------- |
| **rds-sph**            | 인바운드   | MYSQL/Aurora | TCP      | 3306 | bastion-ec2, lambda-private |
|                        | 아웃바운드 | 모든 트래픽  | 전체     | 전체 | 0.0.0.0/0                   |
| **lambda-private**     | 아웃바운드 | 모든 트래픽  | 전체     | 전체 | 0.0.0.0/0                   |
| **vpce-sns-interface** | 인바운드   | HTTPS        | TCP      | 443  | lambda-private              |
|                        | 아웃바운드 | 모든 트래픽  | 전체     | 전체 | 0.0.0.0/0                   |
| **vpce-ssm-interface** | 인바운드   | HTTPS        | TCP      | 443  | lambda-private, bastion-ec2 |
|                        | 아웃바운드 | 모든 트래픽  | 전체     | 전체 | 0.0.0.0/0                   |
| **bastion-ec2**        | 아웃바운드 | 모든 트래픽  | 전체     | 전체 | 0.0.0.0/0                   |

---
