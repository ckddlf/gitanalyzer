/**
 * 애플리케이션 메인 로직
 */
import { ApiService } from './api.js';
import { UIManager } from './ui.js';
import { PaymentHandler } from './payment.js';

let currentUser = null;

async function init() {
  console.log('🚀 GitPort 초기화 중...');

  // 1. 사용자 정보 로드
  currentUser = await ApiService.fetchUserInfo();

  // 2. UI 업데이트
  updateAuthUI();

  // 3. 글로벌 결제 핸들러 등록 (HTML onclick 대응용)
  window.handlePayment = (type, amount, method) => {
    PaymentHandler.handlePayment(type, amount, method, currentUser?.username);
  };

  // 4. 이벤트 바인딩
  bindEvents();

  console.log('✅ 초기화 완료');
}

function updateAuthUI() {
  UIManager.updateUserUI(
    currentUser,
    () => window.location.href = '/logout', // 로그아웃 콜백
    () => UIManager.showSubscriptionModal(currentUser, window.handlePayment) // 모달 콜백
  );
}

function bindEvents() {
  const analyzeBtn = document.querySelector('.analyze-button');
  const repoInput = document.getElementById('repoInput');

  if (analyzeBtn) {
    analyzeBtn.onclick = analyzeRepository;
  }

  if (repoInput) {
    repoInput.onkeypress = (e) => {
      if (e.key === 'Enter') analyzeRepository();
    };
  }

  const downloadResumeBtn = document.getElementById('downloadResume');
  const downloadPortfolioBtn = document.getElementById('downloadPortfolio');

  if (downloadResumeBtn) {
    downloadResumeBtn.onclick = () => UIManager.downloadAsFile('resumeContent', 'resume-project.txt');
  }

  if (downloadPortfolioBtn) {
    downloadPortfolioBtn.onclick = () => UIManager.downloadAsFile('portfolioContent', 'portfolio-project.txt');
  }
}


async function analyzeRepository() {
  const repoInput = document.getElementById('repoInput');
  const repoUrl = repoInput?.value?.trim();

  if (!repoUrl) {
    alert('GitHub 레포지토리 URL을 입력해주세요.');
    return;
  }

  // URL 유효성 검사
  const githubUrlPattern = /^https?:\/\/(www\.)?github\.com\/[\w-]+\/[\w-]+\/?$/;
  if (!githubUrlPattern.test(repoUrl)) {
    alert('올바른 GitHub 레포지토리 URL을 입력해주세요.\n예: https://github.com/username/repository');
    return;
  }

  if (!currentUser || !currentUser.authenticated) {
    if (confirm('로그인이 필요합니다. GitHub로 로그인하시겠습니까?')) {
      window.location.href = '/oauth2/authorization/github';
    }
    return;
  }

  if (!currentUser.canUseService) {
    if (confirm('무료 플랜은 하루 1회만 사용 가능합니다.\n업그레이드하시겠습니까?')) {
      UIManager.showSubscriptionModal(currentUser, window.handlePayment);
    }
    return;
  }

  const loadingOverlay = document.getElementById('loadingOverlay');
  loadingOverlay.classList.add('active');

  try {
    const analysis = await ApiService.analyzeRepository(repoUrl);
    UIManager.displayResults(analysis);

    // 사용자 정보 갱신 (사용 횟수 차감 등 반영)
    currentUser = await ApiService.fetchUserInfo();
    updateAuthUI();
  } catch (error) {
    console.error('분석 오류:', error);
    alert('분석 중 오류가 발생했습니다: ' + error.message);
  } finally {
    loadingOverlay.classList.remove('active');
  }
}

// 부트스트랩
window.addEventListener('DOMContentLoaded', init);
