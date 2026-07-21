import Hls from "hls.js";
import { useEffect, useRef, useState } from "react";

type HlsVideoPlayerProps = {
  src: string | null;
  posterTitle?: string;
};

type QualityOption = {
  label: string;
  levelIndex: number;
};

export function HlsVideoPlayer({ src, posterTitle }: HlsVideoPlayerProps) {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const hlsRef = useRef<Hls | null>(null);
  const [playerError, setPlayerError] = useState<string | null>(null);
  const [qualityOptions, setQualityOptions] = useState<QualityOption[]>([]);
  const [selectedQuality, setSelectedQuality] = useState<number>(-1);
  const [activeQualityLabel, setActiveQualityLabel] = useState<string>("Auto");
  const [qualityState, setQualityState] = useState<"idle" | "loading" | "ready" | "unavailable">("idle");

  useEffect(() => {
    const video = videoRef.current;
    if (!video || !src) {
      setQualityOptions([]);
      setSelectedQuality(-1);
      setActiveQualityLabel("Auto");
      setQualityState("idle");
      return undefined;
    }

    setPlayerError(null);
    setQualityOptions([]);
    setSelectedQuality(-1);
    setActiveQualityLabel("Auto");
    setQualityState("loading");

    const shouldUseNativeHls = !Hls.isSupported() && video.canPlayType("application/vnd.apple.mpegurl");
    if (shouldUseNativeHls) {
      video.src = src;
      setQualityState("unavailable");
      return undefined;
    }

    if (!Hls.isSupported()) {
      setPlayerError("This browser does not support HLS playback in the current setup.");
      setQualityState("unavailable");
      return undefined;
    }

    const hls = new Hls({
      enableWorker: true,
    });
    hlsRef.current = hls;

    hls.loadSource(src);
    hls.attachMedia(video);
    hls.on(Hls.Events.MANIFEST_PARSED, (_, data) => {
      const nextOptions = data.levels.map((level, index) => ({
        label: level.height ? `${level.height}p` : `${Math.round(level.bitrate / 1000)} kbps`,
        levelIndex: index,
      }));

      setQualityOptions(nextOptions);
      setQualityState(nextOptions.length > 0 ? "ready" : "unavailable");
    });
    hls.on(Hls.Events.LEVEL_SWITCHED, (_, data) => {
      const level = hls.levels[data.level];
      if (!level) {
        setActiveQualityLabel("Auto");
        return;
      }

      setActiveQualityLabel(level.height ? `${level.height}p` : `${Math.round(level.bitrate / 1000)} kbps`);
    });
    hls.on(Hls.Events.ERROR, (_, data) => {
      if (data.fatal) {
        setPlayerError("Playback failed while loading the stream.");
        setQualityState("unavailable");
      }
    });

    return () => {
      hlsRef.current = null;
      hls.destroy();
    };
  }, [src]);

  function handleQualityChange(levelIndex: number) {
    setSelectedQuality(levelIndex);

    const hls = hlsRef.current;
    if (!hls) {
      setActiveQualityLabel(levelIndex === -1 ? "Auto" : activeQualityLabel);
      return;
    }

    if (levelIndex === -1) {
      hls.currentLevel = -1;
      hls.nextLevel = -1;
      hls.loadLevel = -1;
      setActiveQualityLabel("Auto");
      return;
    }

    hls.currentLevel = levelIndex;
    hls.nextLevel = levelIndex;
    hls.loadLevel = levelIndex;

    const selectedLevel = hls.levels[levelIndex];
    setActiveQualityLabel(
      selectedLevel?.height ? `${selectedLevel.height}p` : `${Math.round((selectedLevel?.bitrate ?? 0) / 1000)} kbps`,
    );
  }

  return (
    <div className="video-player">
      <div className="video-player__frame">
        {src ? (
          <video ref={videoRef} controls playsInline className="video-player__media" />
        ) : (
          <div className="video-player__placeholder">
            <p>{posterTitle ?? "Select a ready movie to start playback."}</p>
            <span>The HLS session will open here once the movie is streamable.</span>
          </div>
        )}
      </div>

      {src && qualityOptions.length > 0 ? (
        <div className="video-player__quality">
          <div className="video-player__quality-header">
            <div>
              <span className="video-player__quality-label">Playback quality</span>
              <strong>{selectedQuality === -1 ? `Auto (${activeQualityLabel})` : activeQualityLabel}</strong>
            </div>
          </div>

          <div className="video-player__quality-options">
            <button
              type="button"
              className={`quality-chip ${selectedQuality === -1 ? "quality-chip--active" : ""}`}
              onClick={() => handleQualityChange(-1)}
            >
              Auto
            </button>
            {qualityOptions.map((option) => (
              <button
                key={`${option.levelIndex}-${option.label}`}
                type="button"
                className={`quality-chip ${selectedQuality === option.levelIndex ? "quality-chip--active" : ""}`}
                onClick={() => handleQualityChange(option.levelIndex)}
              >
                {option.label}
              </button>
            ))}
          </div>
        </div>
      ) : src ? (
        <div className="video-player__quality video-player__quality--muted">
          <div className="video-player__quality-header">
            <div>
              <span className="video-player__quality-label">Playback quality</span>
              <strong>
                {qualityState === "loading"
                  ? "Loading stream levels..."
                  : "Quality options are not available yet for this stream."}
              </strong>
            </div>
          </div>
        </div>
      ) : null}

      {playerError ? (
        <div className="auth-form__alert" role="alert">
          <span className="auth-form__alert-dot" />
          <p>{playerError}</p>
        </div>
      ) : null}
    </div>
  );
}
