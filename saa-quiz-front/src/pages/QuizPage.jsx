import { useCallback, useEffect, useMemo, useState, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import LanguageToggle from '../components/LanguageToggle.jsx'
import MarkdownBlock from '../components/MarkdownBlock.jsx'
import { useQuiz } from '../context/QuizContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { useUser } from '../context/UserContext.jsx'
import { toggleBookmark } from '../services/bookmarkApi.js'

function QuizPage() {
  const navigate = useNavigate()
  const { authFetch } = useAuth()
  const { user, setUser, status: userStatus } = useUser()
  const {
    mode,
    isSequentialMode,
    isRandomMode,
    isBookmarkedMode,
    language,
    setLanguage,
    currentQuestion,
    currentQuestionId,
    isLoadingCurrent,
    lastError,
    hasNextSequential,
    hasPreviousSequential,
    goToNextSequential,
    goToPreviousSequential,
    startSequential,
    sequentialEndReached,
    setQuestionById,
    totalQuestionsEstimate,
    goToNextRandom,
    goToPreviousRandom,
    hasNextRandom,
    hasPreviousRandom,
    randomExhausted,
    randomCompletionReached,
    startBookmarked,
    goToNextBookmarked,
    goToPreviousBookmarked,
    hasNextBookmarked,
    hasPreviousBookmarked,
    bookmarkedOrder,
    bookmarkIndex,
    goToBookmarkedId,
  } = useQuiz()

  if (!user && userStatus !== 'loading') {
    return (
      <main className="quiz">
        <div className="quiz__empty">
          <h2>로그인이 필요합니다.</h2>
          <button type="button" onClick={() => navigate('/')}>로그인 화면으로 이동</button>
        </div>
      </main>
    )
  }

  if (!user) {
    return (
      <main className="quiz">
        <div className="quiz__empty">
          <h2>사용자 정보를 불러오는 중이에요…</h2>
        </div>
      </main>
    )
  }

  const [selectedChoiceIds, setSelectedChoiceIds] = useState([])
  const [isEvaluated, setIsEvaluated] = useState(false)
  const [isAnswerCorrect, setIsAnswerCorrect] = useState(false)
  const [jumpValue, setJumpValue] = useState('')
  const [jumpError, setJumpError] = useState('')
  const [bookmarkBusy, setBookmarkBusy] = useState(false)
  const [isBookmarkPanelOpen, setBookmarkPanelOpen] = useState(() => {
    if (typeof window === 'undefined') return false
    return window.innerWidth >= 1200
  })
  const pageRef = useRef(null)

  const shouldShowBookmarkSidebar = isBookmarkedMode && bookmarkedOrder.length > 0

  const activeBookmarkId = useMemo(() => {
    if (currentQuestionId != null) return Number(currentQuestionId)
    if (bookmarkIndex >= 0) {
      const fallbackId = bookmarkedOrder[bookmarkIndex]
      if (fallbackId != null) return Number(fallbackId)
    }
    return null
  }, [bookmarkIndex, bookmarkedOrder, currentQuestionId])

  useEffect(() => {
    if (mode == null) {
      startSequential({ resetToFirst: false })
      return
    }

    if (!isSequentialMode) return

    if (currentQuestionId == null) {
      startSequential({ resetToFirst: false })
    }
  }, [mode, isSequentialMode, currentQuestionId, startSequential])

  useEffect(() => {
    if (!isSequentialMode) {
      setJumpError('')
    }
  }, [isSequentialMode])

  const localizedQuestion = useMemo(() => {
    if (!currentQuestion) return null
    const text = currentQuestion.question?.[language] ?? currentQuestion.question?.kr ?? ''
    return text
  }, [currentQuestion, language])

  const localizedChoices = useMemo(() => {
    if (!currentQuestion) return []
    return currentQuestion.choices?.map((choice) => ({
      ...choice,
      displayText: choice.text?.[language] ?? choice.text?.kr ?? '',
    }))
  }, [currentQuestion, language])

  const correctChoiceIds = useMemo(() => {
    if (!currentQuestion) return []
    return (currentQuestion.answer?.choice_ids ?? []).map((id) => Number(id))
  }, [currentQuestion])

  const correctChoiceIdSet = useMemo(() => new Set(correctChoiceIds), [correctChoiceIds])
  const requiredSelectionCount = correctChoiceIds.length

  const bookmarkedIds = useMemo(() => {
    if (!user?.bookmarked_question_ids) return new Set()
    return new Set(user.bookmarked_question_ids.map((id) => Number(id)))
  }, [user])

  const isBookmarked = useMemo(() => {
    if (!currentQuestionId) return false
    return bookmarkedIds.has(Number(currentQuestionId))
  }, [bookmarkedIds, currentQuestionId])

  const errorMessage = useMemo(() => {
    if (!lastError) return null
    if (lastError.message) return lastError.message
    return language === 'en'
      ? 'An unexpected issue occurred while loading the question.'
      : '문제를 불러오는 중 예상치 못한 문제가 발생했어요.'
  }, [lastError, language])

  useEffect(() => {
    if (!pageRef.current) return
    pageRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, [currentQuestionId])

  useEffect(() => {
    setSelectedChoiceIds([])
    if (requiredSelectionCount === 0) {
      setIsEvaluated(true)
      setIsAnswerCorrect(true)
    } else {
      setIsEvaluated(false)
      setIsAnswerCorrect(false)
    }
  }, [currentQuestionId, requiredSelectionCount])

  useEffect(() => {
    if (!shouldShowBookmarkSidebar) return
    if (typeof window === 'undefined') return
    setBookmarkPanelOpen(window.innerWidth >= 1200)
  }, [shouldShowBookmarkSidebar])

  useEffect(() => {
    if (!isSequentialMode) return
    if (currentQuestionId != null) {
      setJumpValue(String(currentQuestionId))
    }
  }, [isSequentialMode, currentQuestionId])

  const evaluateSelection = useCallback(
    (selection) => {
      if (!currentQuestion) return
      if (requiredSelectionCount === 0) {
        setIsEvaluated(true)
        setIsAnswerCorrect(true)
        return
      }

      const selectionSet = new Set(selection)
      let isAllCorrect = selection.length === correctChoiceIds.length
      if (isAllCorrect) {
        for (const id of correctChoiceIds) {
          if (!selectionSet.has(id)) {
            isAllCorrect = false
            break
          }
        }
      }

      if (isAllCorrect) {
        setIsAnswerCorrect(true)
      } else {
        setIsAnswerCorrect(false)
      }

      setIsEvaluated(true)
    },
    [currentQuestion, correctChoiceIds, requiredSelectionCount],
  )

  const handleChoiceToggle = useCallback(
    (choiceId) => {
      if (requiredSelectionCount === 0) return

      setSelectedChoiceIds((prev) => {
        const alreadySelected = prev.includes(choiceId)
        let nextSelection

        if (alreadySelected) {
          nextSelection = prev.filter((id) => id !== choiceId)
        } else {
          if (prev.length >= requiredSelectionCount) {
            return prev
          }
          nextSelection = [...prev, choiceId]
        }

        if (requiredSelectionCount === 0) {
          setIsEvaluated(true)
          setIsAnswerCorrect(true)
        } else if (nextSelection.length === requiredSelectionCount) {
          evaluateSelection(nextSelection)
        } else {
          setIsEvaluated(false)
          setIsAnswerCorrect(false)
        }

        return nextSelection
      })
    },
    [evaluateSelection, requiredSelectionCount],
  )

  const handleJumpInputChange = (event) => {
    setJumpValue(event.target.value)
    if (jumpError) {
      setJumpError('')
    }
  }

  const handleJumpSubmit = (event) => {
    event.preventDefault()
    const trimmed = jumpValue.trim()
    if (!trimmed) {
      setJumpError('문제 번호를 입력해 주세요.')
      return
    }
    const numeric = Number(trimmed)
    if (!Number.isInteger(numeric) || numeric < 1) {
      setJumpError('유효한 문제 번호를 입력해 주세요.')
      return
    }
    if (numeric > totalQuestionsEstimate) {
      setJumpError(`1부터 ${totalQuestionsEstimate} 사이의 번호만 이동할 수 있어요.`)
      return
    }
    setJumpError('')
    setJumpValue(String(numeric))
    setQuestionById(numeric)
  }

  const explanation = currentQuestion?.explanation ?? ''
  const modeLabel = isSequentialMode
    ? '순차 풀이'
    : isRandomMode
      ? '랜덤 풀이'
      : isBookmarkedMode
        ? '북마크 모드'
        : '문제 풀이'
  const questionNumberLabel = currentQuestion?.id ?? currentQuestionId ?? '…'
  const isCardLoading = !currentQuestion || isLoadingCurrent

  const handleBackToLanding = () => {
    navigate('/')
  }

  const handleBookmarkClick = useCallback(async () => {
    if (!currentQuestionId || !user?.email) return
    if (bookmarkBusy) return

    setBookmarkBusy(true)
    try {
      const payload = await toggleBookmark(
        currentQuestionId,
        { email: user.email, id: user.id },
        authFetch,
      )
      if (!payload || typeof payload.status !== 'string') {
        throw new Error('Unexpected bookmark response format')
      }

      setUser((prev) => {
        if (!prev) return prev
        const nextBookmarks = new Set(prev.bookmarked_question_ids || [])
        if (payload.status === 'added') {
          nextBookmarks.add(Number(currentQuestionId))
        } else if (payload.status === 'removed') {
          nextBookmarks.delete(Number(currentQuestionId))
        }
        return {
          ...prev,
          bookmarked_question_ids: Array.from(nextBookmarks).sort((a, b) => a - b),
        }
      })
    } catch (bookmarkError) {
      console.error('Failed to toggle bookmark', bookmarkError)
    } finally {
      setBookmarkBusy(false)
    }
  }, [authFetch, bookmarkBusy, currentQuestionId, setUser, user])

  const handleBookmarkPanelToggle = useCallback(() => {
    setBookmarkPanelOpen((prev) => !prev)
  }, [])

  const handleBookmarkSelect = useCallback(
    (targetId) => {
      if (targetId == null) return
      goToBookmarkedId(targetId)
      if (typeof window !== 'undefined' && window.innerWidth < 1200) {
        setBookmarkPanelOpen(false)
      }
    },
    [goToBookmarkedId],
  )

  useEffect(() => {
    const handleKeyDown = (event) => {
      if (!currentQuestion || isLoadingCurrent) return

      const activeElement = document.activeElement
      if (
        activeElement &&
        (activeElement.tagName === 'INPUT' ||
          activeElement.tagName === 'TEXTAREA' ||
          activeElement.isContentEditable)
      ) {
        return
      }

      const key = event.key.toLowerCase()
      const digitMatch = key.match(/^[1-9]$/)

      if (digitMatch) {
        const idx = Number(digitMatch[0]) - 1
        const targetChoice = localizedChoices[idx]
        if (targetChoice) {
          event.preventDefault()
          handleChoiceToggle(Number(targetChoice.id))
        }
        return
      }

      if (key === 'q') {
        event.preventDefault()
        if (isSequentialMode && hasPreviousSequential) {
          goToPreviousSequential()
        } else if (isRandomMode && hasPreviousRandom) {
          goToPreviousRandom()
        } else if (isBookmarkedMode && hasPreviousBookmarked) {
          goToPreviousBookmarked()
        }
        return
      }

      if (key === 'e') {
        event.preventDefault()
        if (isSequentialMode && hasNextSequential) {
          goToNextSequential()
        } else if (isRandomMode && hasNextRandom) {
          goToNextRandom()
        } else if (isBookmarkedMode && hasNextBookmarked) {
          goToNextBookmarked()
        }
        return
      }

      if (key === ' ') {
        event.preventDefault()
        if (!bookmarkBusy && currentQuestionId && user?.email) {
          handleBookmarkClick()
        }
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [
    currentQuestion,
    isLoadingCurrent,
    localizedChoices,
    handleChoiceToggle,
    isSequentialMode,
    isRandomMode,
    isBookmarkedMode,
    hasPreviousSequential,
    hasNextSequential,
    goToPreviousSequential,
    goToNextSequential,
    hasPreviousRandom,
    hasNextRandom,
    goToPreviousRandom,
    goToNextRandom,
    hasPreviousBookmarked,
    hasNextBookmarked,
    goToPreviousBookmarked,
    goToNextBookmarked,
    bookmarkBusy,
    currentQuestionId,
    user,
    handleBookmarkClick,
  ])

  if (lastError && !isLoadingCurrent && !currentQuestion) {
    return (
      <main className="quiz">
        <div className="quiz__empty">
          <h2>문제를 불러오는 데 실패했어요.</h2>
          <p>{lastError.message ?? '잠시 후 다시 시도해 주세요.'}</p>
          <button type="button" onClick={() => navigate('/')}>모드 선택으로 돌아가기</button>
        </div>
      </main>
    )
  }

  const showExplanation = isEvaluated && Boolean(explanation)

  const getChoiceStatusClasses = (choiceId, isSelected) => {
    if (!isEvaluated) {
      const base = ['choice-list__item--selectable']
      if (isSelected) base.push('choice-list__item--selected')
      return base
    }

    const classes = []
    const isCorrectChoice = correctChoiceIdSet.has(choiceId)

    if (isSelected && isCorrectChoice) classes.push('choice-list__item--user-correct')
    if (isSelected && !isCorrectChoice) classes.push('choice-list__item--user-wrong')
    if (!isSelected && isCorrectChoice && !isAnswerCorrect) classes.push('choice-list__item--correct-answer')
    return classes
  }

  return (
    <main className="quiz" ref={pageRef}>
      <header className="quiz__header">
        <button type="button" className="quiz__back" onClick={handleBackToLanding}>
          모드 선택으로
        </button>
        <div className="quiz__header-info">
          <span className="quiz__mode-chip">{modeLabel}</span>
        </div>
        <LanguageToggle value={language} onChange={setLanguage} />
      </header>

      {errorMessage && currentQuestion ? (
        <div className="quiz__alert" role="status">{errorMessage}</div>
      ) : null}

      {shouldShowBookmarkSidebar ? (
        <button
          type="button"
          className="bookmark-sidebar__mobile-toggle"
          onClick={handleBookmarkPanelToggle}
          aria-expanded={isBookmarkPanelOpen}
        >
          {isBookmarkPanelOpen ? '북마크 닫기' : '북마크 목록'}
        </button>
      ) : null}

      <div className={`quiz__content${shouldShowBookmarkSidebar ? ' quiz__content--with-sidebar' : ''}`}>
        {shouldShowBookmarkSidebar ? (
          <nav
            className={`bookmark-sidebar${isBookmarkPanelOpen ? ' bookmark-sidebar--open' : ''}`}
            aria-label="북마크 문제 이동"
            aria-hidden={!isBookmarkPanelOpen && shouldShowBookmarkSidebar ? 'true' : undefined}
          >
            <div className="bookmark-sidebar__header">
              <span className="bookmark-sidebar__title">북마크</span>
              <span className="bookmark-sidebar__count">{bookmarkedOrder.length}</span>
            </div>
            <ul className="bookmark-sidebar__list">
              {bookmarkedOrder.map((id) => {
                const numericId = Number(id)
                const isActive = activeBookmarkId === numericId
                return (
                  <li key={numericId} className="bookmark-sidebar__item">
                    <button
                      type="button"
                      className={`bookmark-sidebar__link${isActive ? ' bookmark-sidebar__link--active' : ''}`}
                      onClick={() => handleBookmarkSelect(numericId)}
                      aria-current={isActive ? 'true' : undefined}
                    >
                      <span className="bookmark-sidebar__pill">#{numericId}</span>
                    </button>
                  </li>
                )
              })}
            </ul>
          </nav>
        ) : null}

        <section className="question-card">
          <header className="question-card__header">
            <div className="question-card__meta">
              <h2 className="question-card__title">문제 #{questionNumberLabel}</h2>
              <button
                type="button"
                className={`bookmark-button${isBookmarked ? ' bookmark-button--active' : ''}`}
                onClick={handleBookmarkClick}
                aria-label={
                  isBookmarked
                    ? `문제 ${questionNumberLabel} 북마크 해제`
                    : `문제 ${questionNumberLabel} 북마크`
                }
                aria-pressed={isBookmarked}
                disabled={bookmarkBusy || !user?.id || isCardLoading}
              >
                <span
                  className={`material-symbols-outlined bookmark-button__icon${isBookmarked ? ' bookmark-button__icon--filled' : ''}`}
                  aria-hidden="true"
                >
                  bookmark
                </span>
                <span className="bookmark-button__label">{isBookmarked ? '북마크됨' : '북마크'}</span>
              </button>
            </div>
            {isSequentialMode ? (
              <form className="question-card__jump" onSubmit={handleJumpSubmit}>
                <input
                  id="quiz-jump-input"
                  type="number"
                  min="1"
                  step="1"
                  inputMode="numeric"
                  pattern="\\d*"
                  aria-label="문제 번호"
                  className="question-card__jump-input"
                  value={jumpValue}
                  onChange={handleJumpInputChange}
                />
                <span className="question-card__jump-total">/ {totalQuestionsEstimate}</span>
                <button type="submit" className="question-card__jump-button">이동</button>
              </form>
            ) : null}
          </header>

          {isSequentialMode && jumpError ? (
            <p className="question-card__jump-error">{jumpError}</p>
          ) : null}

          <div className="question-card__body">
            {isCardLoading ? (
              <div className="question-card__loading">
                <p>문제를 불러오는 중이에요…</p>
              </div>
            ) : (
              <>
                <MarkdownBlock text={localizedQuestion} className="question-card__question" />

                <div className="question-card__section">
                  <ul className="choice-list">
                    {localizedChoices.map((choice) => {
                      const numericId = Number(choice.id)
                      const isSelected = selectedChoiceIds.includes(numericId)
                      const className = [
                        'choice-list__item',
                        ...getChoiceStatusClasses(numericId, isSelected),
                      ]
                        .filter(Boolean)
                        .join(' ')

                      return (
                        <li
                          key={choice.id}
                          className={className}
                          role="checkbox"
                          tabIndex={isEvaluated ? -1 : 0}
                          aria-checked={isSelected}
                          onClick={() => handleChoiceToggle(numericId)}
                          onKeyDown={(event) => {
                            if (event.key === ' ' || event.key === 'Enter') {
                              event.preventDefault()
                              handleChoiceToggle(numericId)
                            }
                          }}
                        >
                          <span className="choice-list__label">{choice.label}. </span>
                          <MarkdownBlock text={choice.displayText} className="choice-list__text" inline />
                        </li>
                      )
                    })}
                  </ul>
                  {!isEvaluated && requiredSelectionCount > 0 ? (
                    <p className="choice-hint">정답은 {requiredSelectionCount}개입니다. 보기 {requiredSelectionCount}개를 선택하면 채점이 진행됩니다.</p>
                  ) : null}
                </div>

                {showExplanation ? (
                  <div className="question-card__section">
                    <h3 className="question-card__section-title">해설</h3>
                    <MarkdownBlock text={explanation} className="question-card__explanation" />
                  </div>
                ) : null}
              </>
            )}
          </div>
        </section>
      </div>


      <footer className="quiz__footer">
        {isSequentialMode ? (
          <div className="quiz__nav">
            <button
              type="button"
              className="quiz__nav-button"
              onClick={goToPreviousSequential}
              disabled={!hasPreviousSequential || isLoadingCurrent}
            >
              이전 문제
            </button>
            <button
              type="button"
              className="quiz__nav-button quiz__nav-button--accent"
              onClick={goToNextSequential}
              disabled={!hasNextSequential || isLoadingCurrent}
            >
              다음 문제
            </button>
          </div>
        ) : null}

        {isRandomMode ? (
          <div className="quiz__nav">
            <button
              type="button"
              className="quiz__nav-button"
              onClick={goToPreviousRandom}
              disabled={!hasPreviousRandom || isLoadingCurrent}
            >
              이전 문제
            </button>
            <button
              type="button"
              className="quiz__nav-button quiz__nav-button--accent"
              onClick={goToNextRandom}
              disabled={!hasNextRandom || isLoadingCurrent}
            >
              다른 문제
            </button>
          </div>
        ) : null}

        {isBookmarkedMode ? (
          <div className="quiz__nav">
            <button
              type="button"
              className="quiz__nav-button"
              onClick={goToPreviousBookmarked}
              disabled={!hasPreviousBookmarked || isLoadingCurrent}
            >
              이전 북마크
            </button>
            <button
              type="button"
              className="quiz__nav-button quiz__nav-button--accent"
              onClick={goToNextBookmarked}
              disabled={!hasNextBookmarked || isLoadingCurrent}
            >
              다음 북마크
            </button>
          </div>
        ) : null}

        {isSequentialMode && sequentialEndReached ? (
          <span className="quiz__end-indicator">마지막 문제까지 도달했어요.</span>
        ) : null}

        {isRandomMode && randomCompletionReached ? (
          <span className="quiz__end-indicator">모든 문제를 확인했습니다.</span>
        ) : null}
      </footer>

   </main>
  )
}

export default QuizPage
