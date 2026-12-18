import { useEffect, useState } from 'react';
import {
  isSpeechSynthesisSupported,
  speakText,
  stopSpeaking,
} from '../utils/speech';

export default function SpeakButton({
  text,
  language = 'en',
  label = 'Read Aloud',
  compact = false,
}) {
  const [speaking, setSpeaking] = useState(false);

  useEffect(() => {
    return () => {
      stopSpeaking();
    };
  }, [text]);

  if (!isSpeechSynthesisSupported() || !text || !text.trim()) {
    return null;
  }

  function handleToggle() {
    if (speaking) {
      stopSpeaking();
      setSpeaking(false);
      return;
    }

    speakText(text, language, {
      onStart: () => setSpeaking(true),
      onEnd: () => setSpeaking(false),
      onError: () => setSpeaking(false),
    });
  }

  return (
    <button
      type="button"
      className={`btn btn-outline ${compact ? 'btn-compact' : ''} ${speaking ? 'btn-speaking' : ''}`}
      onClick={handleToggle}
      aria-pressed={speaking}
      title={speaking ? 'Stop reading' : label}
    >
      {speaking ? '■ Stop Audio' : `🔊 ${label}`}
    </button>
  );
}
