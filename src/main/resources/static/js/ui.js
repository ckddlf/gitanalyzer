/**
 * UI 렌더링 및 모달 관련 모듈
 */
import { ApiService } from './api.js';

export const UIManager = {
  /**
   * 사용자 프로필 및 알림 UI 업데이트
   */
  updateUserUI(user, onLogout, onShowModal) {
    const header = document.querySelector('header');
    let controlsWrapper = document.querySelector('.user-controls-wrapper');

    if (!user || !user.authenticated) {
      if (controlsWrapper) controlsWrapper.remove();
      return;
    }

    if (!controlsWrapper) {
      controlsWrapper = document.createElement('div');
      controlsWrapper.className = 'user-controls-wrapper';
      header.appendChild(controlsWrapper);
    }

    controlsWrapper.innerHTML = `
            <div class="user-profile-card" id="profileCard">
                <div class="user-avatar">${user.username.charAt(0).toUpperCase()}</div>
                <div style="display: flex; flex-direction: column;">
                    <span style="font-size: 0.875rem; font-weight: 600;">${user.username}</span>
                    <span style="font-size: 0.75rem; color: var(--text-secondary);">${this.getSubscriptionText(user.subscriptionType)}</span>
                </div>
            </div>
            <button class="upgrade-button" id="upgradeBtn">
                ${user.subscriptionType === 'FREE' ? '💳 업그레이드' : '💎 플랜 관리'}
            </button>
        `;

    document.getElementById('profileCard').onclick = () => {
      if (confirm('로그아웃 하시겠습니까?')) onLogout();
    };

    document.getElementById('upgradeBtn').onclick = onShowModal;
  },

  getSubscriptionText(type) {
    const types = { 'MONTHLY': '월 구독', 'DAILY': '24시간 패스', 'FREE': '무료 플랜' };
    return types[type] || '무료 플랜';
  },

  /**
   * 분석 결과 렌더링
   */
  displayResults(analysis) {
    const { repositoryInfo, resumeContent, portfolioContent } = analysis;

    const resumeContainer = document.getElementById('resumeContent');
    const portfolioContainer = document.getElementById('portfolioContent');
    const resultsSection = document.getElementById('resultsSection');

    resumeContainer.innerHTML = `
            <h4>${repositoryInfo.name}</h4>
            <div class="result-item"><strong>개요:</strong> ${resumeContent.overview}</div>
            <div class="result-item"><strong>주요 기능:</strong><ul>${resumeContent.keyFeatures.map(f => `<li>${f}</li>`).join('')}</ul></div>
            <div class="result-item"><strong>기술 스택:</strong> ${resumeContent.techStack.join(', ')}</div>
            <div class="result-item"><strong>기술적 특징:</strong><ul>${resumeContent.technicalHighlights.map(h => `<li>${h}</li>`).join('')}</ul></div>
            <div class="result-item"><strong>성과:</strong> ${resumeContent.achievements}</div>
        `;

    portfolioContainer.innerHTML = `
            <div class="result-item"><strong>배경:</strong> ${portfolioContent.background}</div>
            <div class="result-item"><strong>요구사항:</strong><ul>${portfolioContent.functionalRequirements.map(r => `<li>${r}</li>`).join('')}</ul></div>
            <div class="result-item"><strong>핵심 구현:</strong><ul>${portfolioContent.coreImplementations.map(i => `<li>${i}</li>`).join('')}</ul></div>
            <div class="result-item"><strong>도전 과제:</strong><ul>${portfolioContent.technicalChallenges.map(c => `<li>${c}</li>`).join('')}</ul></div>
            <div class="result-item"><strong>해결 과정:</strong><ul>${portfolioContent.problemSolving.map(s => `<li>${s}</li>`).join('')}</ul></div>
        `;

    resultsSection.style.display = 'block';
    resultsSection.classList.add('active');
    resultsSection.scrollIntoView({ behavior: 'smooth' });
  },

  /**
   * 구독 모달 표시
   */
  showSubscriptionModal(user, onPay) {
    const modal = document.createElement('div');
    modal.className = 'subscription-modal';
    modal.innerHTML = `
            <div class="modal-overlay"></div>
            <div class="modal-content">
                <h2 style="margin-bottom: 2rem; font-size: 2rem; text-align: center;">구독 플랜 선택</h2>
                <div class="subscription-plans">
                    ${this.renderPlanCard({
      title: '무료 플랜',
      price: '₩0',
      features: ['하루 1회 분석', '기본 이력서 생성', '기본 포트폴리오 생성'],
      buttonText: '현재 플랜',
      isCurrent: user.subscriptionType === 'FREE'
    })}
                    ${this.renderPlanCard({
      title: '24시간 패스',
      price: '₩2,900',
      period: '/24시간',
      features: ['24시간 무제한 분석', '프리미엄 이력서 생성', '상세 포트폴리오 생성', '전체 코드 분석'],
      badge: '인기',
      featured: true
    })}
                    ${this.renderPlanCard({
      title: '월 구독',
      price: '₩9,900',
      period: '/월',
      features: ['무제한 분석', '프리미엄 이력서 생성', '상세 포트폴리오 생성', '전체 코드 분석'],
      badge: '최고'
    })}
                </div>
                <button class="close-button">닫기</button>
            </div>
        `;

    document.body.appendChild(modal);

    modal.querySelector('.modal-overlay').onclick = () => modal.remove();
    modal.querySelector('.close-button').onclick = () => modal.remove();
  },

  renderPlanCard({ title, price, period = '', features, badge, featured, isCurrent }) {
    return `
            <div class="plan-card ${featured ? 'featured' : ''}">
                ${badge ? `<span class="plan-badge">${badge}</span>` : ''}
                <h3>${title}</h3>
                <div class="price">${price}<span>${period}</span></div>
                <ul>${features.map(f => `<li>✓ ${f}</li>`).join('')}</ul>
                ${isCurrent ?
        `<button class="payment-btn" style="background: var(--bg-secondary); cursor: default;">현재 플랜</button>` :
        `<div class="payment-methods">
                        <button class="payment-btn kakao" onclick="window.handlePayment('${title === '월 구독' ? 'MONTHLY' : 'DAILY'}', ${price.replace(/[^0-9]/g, '')}, 'kakao')">💛 카카오페이</button>
                        <button class="payment-btn toss" onclick="window.handlePayment('${title === '월 구독' ? 'MONTHLY' : 'DAILY'}', ${price.replace(/[^0-9]/g, '')}, 'toss')">💙 토스페이</button>
                    </div>`
      }
            </div>
        `;
  },

  /**
   * 분석 결과 다운로드
   */
  downloadAsFile(contentId, filename) {
    const content = document.getElementById(contentId).innerText;
    const blob = new Blob([content], { type: 'text/plain' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  }
};
