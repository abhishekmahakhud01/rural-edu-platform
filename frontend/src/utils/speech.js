import { getSpeechLocale } from '../i18n/translations';

export function isSpeechSynthesisSupported() {
  return typeof window !== 'undefined' && 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
}

export function isSpeechRecognitionSupported() {
  if (typeof window === 'undefined') {
    return false;
  }
  return Boolean(window.SpeechRecognition || window.webkitSpeechRecognition);
}

export function stopSpeaking() {
  if (isSpeechSynthesisSupported()) {
    window.speechSynthesis.cancel();
  }
}

export function speakText(text, language = 'en', { onStart, onEnd, onError } = {}) {
  if (!isSpeechSynthesisSupported() || !text || !text.trim()) {
    if (onError) {
      onError('Text-to-Speech is not supported in this browser.');
    }
    return;
  }

  window.speechSynthesis.cancel();
  const locale = getSpeechLocale(language);
  const utterance = new window.SpeechSynthesisUtterance(text);
  utterance.lang = locale;
  utterance.rate = 0.95;

  const voices = window.speechSynthesis.getVoices();
  const prefix = locale.split('-')[0].toLowerCase();
  const matchingVoice =
    voices.find((v) => v.lang && v.lang.toLowerCase() === locale.toLowerCase()) ||
    voices.find((v) => v.lang && v.lang.toLowerCase().startsWith(prefix));
  if (matchingVoice) {
    utterance.voice = matchingVoice;
  }

  utterance.onstart = () => onStart && onStart();
  utterance.onend = () => onEnd && onEnd();
  utterance.onerror = () => onError && onError('Could not play audio.');

  window.speechSynthesis.speak(utterance);
}

export function startVoiceRecognition(language = 'en', { onResult, onError, onEnd } = {}) {
  if (!isSpeechRecognitionSupported()) {
    if (onError) {
      onError('Voice input is supported in Chrome and Edge browsers.');
    }
    return null;
  }

  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
  const recognition = new SpeechRecognition();
  recognition.lang = getSpeechLocale(language);
  recognition.interimResults = false;
  recognition.maxAlternatives = 1;

  recognition.onresult = (event) => {
    const transcript = event.results?.[0]?.[0]?.transcript?.trim();
    if (transcript && onResult) {
      onResult(transcript);
    }
  };
  recognition.onerror = (event) => {
    if (onError) {
      const reason = event.error === 'not-allowed'
        ? 'Microphone permission was denied.'
        : `Voice input error: ${event.error || 'could not hear speech'}.`;
      onError(reason);
    }
  };
  recognition.onend = () => {
    if (onEnd) {
      onEnd();
    }
  };

  recognition.start();
  return recognition;
}
