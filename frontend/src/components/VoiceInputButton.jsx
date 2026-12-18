import { useEffect, useRef, useState } from 'react';
import {
  isSpeechRecognitionSupported,
  startVoiceRecognition,
} from '../utils/speech';

export default function VoiceInputButton({
  language = 'en',
  onTranscript,
  label = 'Speak',
}) {
  const [listening, setListening] = useState(false);
  const [error, setError] = useState('');
  const recognitionRef = useRef(null);

  useEffect(() => {
    return () => {
      if (recognitionRef.current) {
        try {
          recognitionRef.current.stop();
        } catch {
          // Ignore cleanup errors
        }
      }
    };
  }, []);

  if (!isSpeechRecognitionSupported()) {
    return null;
  }

  function handleToggle() {
    setError('');
    if (listening && recognitionRef.current) {
      recognitionRef.current.stop();
      setListening(false);
      return;
    }

    try {
      const recognition = startVoiceRecognition(language, {
        onResult: (transcript) => {
          if (onTranscript) {
            onTranscript(transcript);
          }
        },
        onError: (msg) => {
          setError(msg);
          setListening(false);
        },
        onEnd: () => {
          setListening(false);
          recognitionRef.current = null;
        },
      });
      recognitionRef.current = recognition;
      setListening(Boolean(recognition));
    } catch {
      setError('Could not start microphone.');
      setListening(false);
    }
  }

  return (
    <div className="voice-control">
      <button
        type="button"
        className={`btn btn-outline btn-compact ${listening ? 'btn-listening' : ''}`}
        onClick={handleToggle}
        aria-pressed={listening}
      >
        {listening ? '🎙 Listening... (Stop)' : `🎤 ${label}`}
      </button>
      {error && <span className="field-error">{error}</span>}
    </div>
  );
}
