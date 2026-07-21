import { useEffect, useMemo, useState } from "react";
import { HlsVideoPlayer } from "../../components/feature/HlsVideoPlayer";
import { Button } from "../../components/ui/Button";
import { SectionBadge } from "../../components/ui/SectionBadge";
import { StatPill } from "../../components/ui/StatPill";
import type { AuthCredentials, AuthUser } from "../../services/auth";
import {
  createStreamingSession,
  createMovie,
  deleteMovie,
  listMovies,
  subscribeToMovieLifecycle,
  uploadMovieVideo,
  type CreateMoviePayload,
  type MovieLifecycleConnectionState,
  type MovieLifecycleEvent,
  type MovieRenditionReadyEvent,
  type MovieRecord,
  type MovieSearchFilters,
  type StreamingSession,
  type VideoUploadResult,
} from "../../services/movies";
import type { AppPage } from "../../types/navigation";

type OperatorDashboardProps = {
  user: AuthUser;
  credentials: AuthCredentials;
  activePage: AppPage;
  onNavigate: (page: AppPage) => void;
};

const initialMovieForm: CreateMoviePayload = {
  title: "",
  genre: "",
  description: "",
};

const initialMovieSearch: MovieSearchFilters = {
  title: "",
  genre: "",
  status: "",
};

const EXPECTED_RENDITIONS = ["360p", "480p", "720p", "1080p"] as const;
type RenditionStatus = "pending" | "ready" | "failed";
type RenditionStateMap = Record<string, RenditionStatus>;

function createPendingRenditions(): RenditionStateMap {
  return Object.fromEntries(EXPECTED_RENDITIONS.map((rendition) => [rendition, "pending"])) as RenditionStateMap;
}

function parseFailedRendition(failureReason: string | null): string | null {
  if (!failureReason) {
    return null;
  }

  const match = failureReason.match(/rendition\s+(1080p|720p|480p|360p)/i);
  return match?.[1] ?? null;
}

function deriveRenditionsFromMovie(movie: MovieRecord): RenditionStateMap {
  const renditions = createPendingRenditions();

  if (movie.status === "READY") {
    EXPECTED_RENDITIONS.forEach((rendition) => {
      renditions[rendition] = "ready";
    });
    return renditions;
  }

  if (movie.status === "FAILED") {
    const failedRendition = parseFailedRendition(movie.failureReason);
    if (failedRendition) {
      renditions[failedRendition] = "failed";
    }
  }

  return renditions;
}

function normalizeFilterValue(value: string | undefined): string {
  return value?.trim().toLowerCase() ?? "";
}

function matchesMovieSearch(movie: MovieRecord, filters: MovieSearchFilters): boolean {
  const title = normalizeFilterValue(filters.title);
  const genre = normalizeFilterValue(filters.genre);
  const status = normalizeFilterValue(filters.status);

  if (title && !movie.title.toLowerCase().includes(title)) {
    return false;
  }

  if (genre && movie.genre.toLowerCase() !== genre) {
    return false;
  }

  if (status && movie.status.toLowerCase() !== status) {
    return false;
  }

  return true;
}

export function OperatorDashboard({ user, credentials, activePage, onNavigate }: OperatorDashboardProps) {
  const [movieForm, setMovieForm] = useState<CreateMoviePayload>(initialMovieForm);
  const [videoFile, setVideoFile] = useState<File | null>(null);
  const [createdMovie, setCreatedMovie] = useState<MovieRecord | null>(null);
  const [uploadResult, setUploadResult] = useState<VideoUploadResult | null>(null);
  const [movies, setMovies] = useState<MovieRecord[]>([]);
  const [renditionsByMovieId, setRenditionsByMovieId] = useState<Record<string, RenditionStateMap>>({});
  const [movieSearch, setMovieSearch] = useState<MovieSearchFilters>(initialMovieSearch);
  const [moviesLoading, setMoviesLoading] = useState(true);
  const [libraryError, setLibraryError] = useState<string | null>(null);
  const [libraryFeedback, setLibraryFeedback] = useState<string | null>(null);
  const [lifecycleConnectionState, setLifecycleConnectionState] = useState<MovieLifecycleConnectionState>("connecting");
  const [selectedMovieId, setSelectedMovieId] = useState<string | null>(null);
  const [streamingSession, setStreamingSession] = useState<StreamingSession | null>(null);
  const [streamingError, setStreamingError] = useState<string | null>(null);
  const [streamingSuccess, setStreamingSuccess] = useState<string | null>(null);
  const [streamingLoading, setStreamingLoading] = useState(false);
  const [streamingTransition, setStreamingTransition] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [deletingMovieId, setDeletingMovieId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const selectedMovie = useMemo(() => movies.find((movie) => movie.id === selectedMovieId) ?? null, [movies, selectedMovieId]);

  useEffect(() => {
    void loadMovies();
  }, []);

  useEffect(() => {
    const unsubscribe = subscribeToMovieLifecycle(
      handleMovieLifecycleEvent,
      handleMovieRenditionReady,
      setLifecycleConnectionState,
    );
    return unsubscribe;
  }, [selectedMovieId]);

  useEffect(() => {
    if (activePage !== "streaming" || !streamingTransition) {
      return undefined;
    }

    const timeoutId = window.setTimeout(() => setStreamingTransition(false), 520);
    return () => window.clearTimeout(timeoutId);
  }, [activePage, streamingTransition]);

  async function loadMovies() {
    setMoviesLoading(true);
    setLibraryError(null);

    try {
      const nextMovies = await listMovies(movieSearch);
      setMovies(nextMovies);
      setRenditionsByMovieId(
        Object.fromEntries(nextMovies.map((movie) => [movie.id, deriveRenditionsFromMovie(movie)])),
      );

      if (!selectedMovieId && nextMovies.length > 0) {
        const preferred = nextMovies.find((movie) => movie.status === "READY") ?? nextMovies[0];
        setSelectedMovieId(preferred.id);
      }
    } catch (loadError) {
      setLibraryError(loadError instanceof Error ? loadError.message : "Unable to load the movie library.");
    } finally {
      setMoviesLoading(false);
    }
  }

  function handleMovieSearchSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void loadMovies();
  }

  function resetMovieSearch() {
    setMovieSearch(initialMovieSearch);
    void loadMoviesWithFilters(initialMovieSearch);
  }

  async function loadMoviesWithFilters(filters: MovieSearchFilters) {
    setMoviesLoading(true);
    setLibraryError(null);

    try {
      const nextMovies = await listMovies(filters);
      setMovies(nextMovies);
      setRenditionsByMovieId(
        Object.fromEntries(nextMovies.map((movie) => [movie.id, deriveRenditionsFromMovie(movie)])),
      );

      if (!selectedMovieId && nextMovies.length > 0) {
        const preferred = nextMovies.find((movie) => movie.status === "READY") ?? nextMovies[0];
        setSelectedMovieId(preferred.id);
      }
    } catch (loadError) {
      setLibraryError(loadError instanceof Error ? loadError.message : "Unable to load the movie library.");
    } finally {
      setMoviesLoading(false);
    }
  }

  function handleMovieLifecycleEvent(event: MovieLifecycleEvent) {
    setMovies((currentMovies) => {
      const matchesActiveFilters = matchesMovieSearch(event.movie, movieSearch);

      if (event.lifecycle === "DELETED") {
        return currentMovies.filter((movie) => movie.id !== event.movie.id);
      }

      const existingIndex = currentMovies.findIndex((movie) => movie.id === event.movie.id);
      if (!matchesActiveFilters) {
        if (existingIndex === -1) {
          return currentMovies;
        }

        return currentMovies.filter((movie) => movie.id !== event.movie.id);
      }

      if (existingIndex === -1) {
        return [event.movie, ...currentMovies];
      }

      const nextMovies = [...currentMovies];
      nextMovies[existingIndex] = event.movie;
      return nextMovies;
    });

    if (event.lifecycle === "DELETED" && event.movie.id === selectedMovieId) {
      setRenditionsByMovieId((current) => {
        const next = { ...current };
        delete next[event.movie.id];
        return next;
      });
      setSelectedMovieId(null);
      setStreamingSession(null);
      setStreamingSuccess(null);
      setStreamingError("The selected movie was removed from the catalog.");
      return;
    }

    if (event.lifecycle === "QUEUED") {
      setRenditionsByMovieId((current) => ({
        ...current,
        [event.movie.id]: createPendingRenditions(),
      }));
    }

    if (event.lifecycle === "ENCODING") {
      setRenditionsByMovieId((current) => ({
        ...current,
        [event.movie.id]: createPendingRenditions(),
      }));
    }

    if (event.lifecycle === "FAILED") {
      setRenditionsByMovieId((current) => {
        const existing = current[event.movie.id] ?? createPendingRenditions();
        const failedRendition = parseFailedRendition(event.movie.failureReason);
        if (!failedRendition) {
          return {
            ...current,
            [event.movie.id]: existing,
          };
        }

        return {
          ...current,
          [event.movie.id]: {
            ...existing,
            [failedRendition]: "failed",
          },
        };
      });
    }

    if (event.lifecycle === "READY") {
      setRenditionsByMovieId((current) => ({
        ...current,
        [event.movie.id]: Object.fromEntries(EXPECTED_RENDITIONS.map((rendition) => [rendition, "ready"])) as RenditionStateMap,
      }));
    }

    if (event.movie.id === selectedMovieId && event.movie.status !== "READY") {
      setStreamingSession(null);
    }

    if (!selectedMovieId) {
      setSelectedMovieId(event.movie.id);
    }
  }

  function handleMovieRenditionReady(event: MovieRenditionReadyEvent) {
    setRenditionsByMovieId((current) => {
      const existing = current[event.movieId] ?? createPendingRenditions();

      return {
        ...current,
        [event.movieId]: {
          ...existing,
          [event.rendition]: "ready",
        },
      };
    });
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setFeedback(null);

    if (!movieForm.title || !movieForm.genre || !movieForm.description) {
      setError("Complete the movie details before submitting.");
      return;
    }

    if (!videoFile) {
      setError("Choose a video file to upload.");
      return;
    }

    setSubmitting(true);

    try {
      const movie = await createMovie(credentials, movieForm);
      setCreatedMovie(movie);
      setSelectedMovieId(movie.id);

      const upload = await uploadMovieVideo(credentials, movie.id, videoFile);
      setUploadResult(upload);
      setFeedback("Movie created and queued for encoding.");
      setMovieForm(initialMovieForm);
      setVideoFile(null);
      await loadMovies();
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : "Unable to complete the upload flow.");
    } finally {
      setSubmitting(false);
    }
  }

  async function handleStartPlayback(movie: MovieRecord) {
    setSelectedMovieId(movie.id);
    setStreamingError(null);
    setStreamingSuccess(null);
    setStreamingLoading(true);
    setStreamingTransition(true);
    onNavigate("streaming");

    try {
      const session = await createStreamingSession(movie.id);
      setStreamingSession(session);
      setStreamingSuccess(`Streaming session started for ${movie.title}.`);
    } catch (sessionError) {
      setStreamingSession(null);
      setStreamingError(sessionError instanceof Error ? sessionError.message : "Unable to initialize playback.");
    } finally {
      setStreamingLoading(false);
    }
  }

  async function handleDeleteMovie(movie: MovieRecord) {
    const confirmed = window.confirm(`Delete "${movie.title}" from the catalog?`);
    if (!confirmed) {
      return;
    }

    setDeletingMovieId(movie.id);
    setLibraryError(null);
    setLibraryFeedback(null);
    setStreamingError(null);

    try {
      await deleteMovie(credentials, movie.id);
      setLibraryFeedback(`Deleted ${movie.title} from the catalog.`);

      setMovies((currentMovies) => currentMovies.filter((currentMovie) => currentMovie.id !== movie.id));
      setRenditionsByMovieId((current) => {
        const next = { ...current };
        delete next[movie.id];
        return next;
      });

      if (selectedMovieId === movie.id) {
        setSelectedMovieId(null);
        setStreamingSession(null);
        setStreamingSuccess(null);
      }
    } catch (deleteError) {
      setLibraryError(deleteError instanceof Error ? deleteError.message : "Unable to delete the movie.");
    } finally {
      setDeletingMovieId(null);
    }
  }

  const lifecycleConnectionLabel =
    lifecycleConnectionState === "connected"
      ? "Live updates connected"
      : lifecycleConnectionState === "connecting"
        ? "Connecting live updates"
        : "Live updates disconnected";

  const lifecycleConnectionMessage =
    lifecycleConnectionState === "connected"
      ? "Movie state changes will appear here in real time."
      : lifecycleConnectionState === "connecting"
        ? "Opening the live movie lifecycle stream."
        : "Realtime sync is temporarily unavailable. You can still use Refresh library.";

  const readyRenditionCount = Object.values(renditionsByMovieId).reduce(
    (total, renditions) => total + Object.values(renditions).filter((status) => status === "ready").length,
    0,
  );

  if (activePage === "discover") {
    const ready = movies.filter((movie) => movie.status === "READY").length;
    const queued = movies.filter((movie) => movie.status === "QUEUED").length;
    const encoding = movies.filter((movie) => movie.status === "ENCODING").length;
    const failed = movies.filter((movie) => movie.status === "FAILED").length;

    return (
      <section className="page-stack">
        <div className="operator-dashboard__hero glass-panel">
          <div className="operator-dashboard__copy">
            <SectionBadge>Platform Overview</SectionBadge>
            <h1>Welcome back, {user.username}.</h1>
            <p className="body-copy">This page is the high-level operator view across catalog, processing, and delivery.</p>

            <div className="operator-dashboard__stats">
              <StatPill label="Signed in" value={user.username} />
              <StatPill label="Library" value={`${movies.length} titles`} />
              <StatPill label="Ready" value={`${ready}`} />
              <StatPill label="Queued" value={`${queued}`} />
              <StatPill label="Encoding" value={`${encoding}`} />
              <StatPill label="Failed" value={`${failed}`} />
              <StatPill label="Realtime" value={lifecycleConnectionState === "connected" ? "Connected" : lifecycleConnectionState === "connecting" ? "Connecting" : "Offline"} />
              <StatPill label="Renditions" value={`${readyRenditionCount} ready`} />
            </div>
          </div>

        </div>

        <div className="panel-grid panel-grid--three">
          <section className="glass-panel page-panel">
            <div className="section-heading">
              <p className="eyebrow">Catalog</p>
              <h2>Movie inventory</h2>
            </div>
            <p className="result-card__empty">{movies.length} record(s) currently tracked.</p>
          </section>
          <section className="glass-panel page-panel">
            <div className="section-heading">
              <p className="eyebrow">Encoding</p>
              <h2>Pipeline state</h2>
            </div>
            <p className="result-card__empty">{queued > 0 ? `${queued} title(s) waiting in the encoding queue.` : "No queued encoding jobs right now."}</p>
            <p className="result-card__empty">{encoding > 0 ? `${encoding} title(s) currently encoding.` : "No active encoding jobs right now."}</p>
            <p className="result-card__empty">{readyRenditionCount} rendition(s) reported ready in this session.</p>
          </section>
          <section className="glass-panel page-panel">
            <div className="section-heading">
              <p className="eyebrow">Streaming</p>
              <h2>Playback readiness</h2>
            </div>
            <p className="result-card__empty">{ready} title(s) are stream-ready.</p>
          </section>
        </div>

        <div className={`live-indicator live-indicator--${lifecycleConnectionState}`}>
          <span className="live-indicator__dot" />
          <div>
            <strong>{lifecycleConnectionLabel}</strong>
            <p>{lifecycleConnectionMessage}</p>
          </div>
        </div>
      </section>
    );
  }

  if (activePage === "movies") {
    return (
      <section className="page-stack">
        <section className="glass-panel page-panel">
          <div className="page-panel__header">
            <div className="section-heading">
              <p className="eyebrow">Movies</p>
              <h2>Catalog and title details</h2>
            </div>
            <Button type="button" onClick={() => void loadMovies()}>
              Refresh library
            </Button>
          </div>

          <div className={`live-indicator live-indicator--${lifecycleConnectionState}`}>
            <span className="live-indicator__dot" />
            <div>
              <strong>{lifecycleConnectionLabel}</strong>
              <p>{lifecycleConnectionMessage}</p>
            </div>
          </div>

          <form className="movie-search" onSubmit={handleMovieSearchSubmit}>
            <label className="field" htmlFor="movie-search-title">
              <span className="field__label">Title</span>
              <input
                id="movie-search-title"
                className="field__control"
                value={movieSearch.title ?? ""}
                onChange={(event) => setMovieSearch((current) => ({ ...current, title: event.target.value }))}
                placeholder="Search by title"
              />
            </label>
            <label className="field" htmlFor="movie-search-genre">
              <span className="field__label">Genre</span>
              <input
                id="movie-search-genre"
                className="field__control"
                value={movieSearch.genre ?? ""}
                onChange={(event) => setMovieSearch((current) => ({ ...current, genre: event.target.value }))}
                placeholder="Fantasy, Sci-Fi..."
              />
            </label>
            <label className="field" htmlFor="movie-search-status">
              <span className="field__label">Status</span>
              <select
                id="movie-search-status"
                className="field__control"
                value={movieSearch.status ?? ""}
                onChange={(event) => setMovieSearch((current) => ({ ...current, status: event.target.value }))}
              >
                <option value="">All statuses</option>
                <option value="PENDING">Pending</option>
                <option value="UPLOADED">Uploaded</option>
                <option value="QUEUED">Queued</option>
                <option value="ENCODING">Encoding</option>
                <option value="READY">Ready</option>
                <option value="FAILED">Failed</option>
              </select>
            </label>
            <div className="movie-search__actions">
              <Button type="submit">Search</Button>
              <Button type="button" variant="secondary" onClick={resetMovieSearch}>
                Clear
              </Button>
            </div>
          </form>

          {libraryError ? (
            <div className="auth-form__alert" role="alert">
              <span className="auth-form__alert-dot" />
              <p>{libraryError}</p>
            </div>
          ) : null}

          {libraryFeedback ? (
            <div className="intake-form__success" role="status">
              <span className="intake-form__success-dot" />
              <p>{libraryFeedback}</p>
            </div>
          ) : null}

          <div className="library-list">
            {moviesLoading ? (
              <div className="loading-state loading-state--compact">
                <span className="loading-state__orb" />
                <p>Loading movie library...</p>
              </div>
            ) : movies.length === 0 ? (
              <div className="empty-state">
                <h3>{movieSearch.title || movieSearch.genre || movieSearch.status ? "No movies match these filters" : "No movies found yet"}</h3>
                <p>{movieSearch.title || movieSearch.genre || movieSearch.status ? "Try clearing or changing the filters to widen the search." : "Create your first title from the Uploads page and it will appear here automatically."}</p>
              </div>
            ) : (
              movies.map((movie) => (
                <article key={movie.id} className={`library-card ${selectedMovieId === movie.id ? "library-card--active" : ""}`}>
                  <div className="library-card__head">
                    <div>
                      <h3>{movie.title}</h3>
                      <p>{movie.genre}</p>
                    </div>
                    <span className={`movie-status movie-status--${movie.status.toLowerCase()}`}>{movie.status}</span>
                  </div>
                  <p className="library-card__description">{movie.description}</p>
                  <div className="rendition-strip">
                    {EXPECTED_RENDITIONS.map((rendition) => {
                      const renditionStatus = renditionsByMovieId[movie.id]?.[rendition] ?? "pending";
                      return (
                        <span
                          key={`${movie.id}-${rendition}`}
                          className={`rendition-chip rendition-chip--${renditionStatus}`}
                        >
                          {rendition}
                        </span>
                      );
                    })}
                  </div>
                  <div className="library-card__actions">
                    <Button variant="secondary" type="button" onClick={() => setSelectedMovieId(movie.id)}>
                      View details
                    </Button>
                    <Button type="button" disabled={movie.status !== "READY"} onClick={() => void handleStartPlayback(movie)}>
                      Play movie
                    </Button>
                    <Button
                      type="button"
                      variant="secondary"
                      disabled={deletingMovieId === movie.id}
                      onClick={() => void handleDeleteMovie(movie)}
                    >
                      {deletingMovieId === movie.id ? "Deleting..." : "Delete"}
                    </Button>
                  </div>
                </article>
              ))
            )}
          </div>
        </section>
      </section>
    );
  }

  if (activePage === "uploads") {
    return (
      <div className="operator-workspace">
        <section className="glass-panel intake-panel">
          <div className="section-heading">
            <p className="eyebrow">Create + Upload</p>
            <h2>New movie intake</h2>
          </div>

          <form className="intake-form" onSubmit={handleSubmit}>
            <label className="field" htmlFor="movie-title">
              <span className="field__label">Title</span>
              <input id="movie-title" className="field__control" value={movieForm.title} onChange={(event) => setMovieForm((current) => ({ ...current, title: event.target.value }))} placeholder="House of Streams" />
            </label>
            <label className="field" htmlFor="movie-genre">
              <span className="field__label">Genre</span>
              <input id="movie-genre" className="field__control" value={movieForm.genre} onChange={(event) => setMovieForm((current) => ({ ...current, genre: event.target.value }))} placeholder="Fantasy" />
            </label>
            <label className="field field--full" htmlFor="movie-description">
              <span className="field__label">Description</span>
              <textarea id="movie-description" className="field__control field__control--textarea" value={movieForm.description} onChange={(event) => setMovieForm((current) => ({ ...current, description: event.target.value }))} placeholder="Short synopsis for the uploaded title" rows={5} />
            </label>
            <label className="field field--full" htmlFor="movie-file">
              <span className="field__label">Video file</span>
              <input id="movie-file" className="field__control field__control--file" type="file" accept="video/*" onChange={(event) => setVideoFile(event.target.files?.[0] ?? null)} />
            </label>
            <div className="intake-form__actions field--full">
              <Button type="submit" disabled={submitting}>{submitting ? "Submitting..." : "Create movie + upload"}</Button>
            </div>
            {error ? <div className="auth-form__alert field--full" role="alert"><span className="auth-form__alert-dot" /><p>{error}</p></div> : null}
            {feedback ? <div className="intake-form__success field--full" role="status"><span className="intake-form__success-dot" /><p>{feedback}</p></div> : null}
          </form>
        </section>

        <section className="glass-panel result-panel">
          <div className="section-heading">
            <p className="eyebrow">Submission State</p>
            <h2>Latest activity</h2>
          </div>
          <div className="result-panel__stack">
            <article className="result-card"><h3>Movie record</h3><p className="result-card__empty">{createdMovie ? `${createdMovie.title} - ${createdMovie.status}` : "No movie created yet."}</p></article>
            <article className="result-card"><h3>Upload result</h3><p className="result-card__empty">{uploadResult ? uploadResult.rawVideoKey : "No upload submitted yet."}</p></article>
            <article className="result-card"><h3>Selected asset</h3><p className="result-card__empty">{videoFile ? videoFile.name : "No file selected yet."}</p></article>
          </div>
        </section>
      </div>
    );
  }

  if (activePage === "encoding") {
    return (
      <section className="page-stack">
        <section className="glass-panel page-panel">
          <div className="section-heading">
            <p className="eyebrow">Encoding</p>
            <h2>Processing states</h2>
          </div>
          <div className={`live-indicator live-indicator--${lifecycleConnectionState}`}>
            <span className="live-indicator__dot" />
            <div>
              <strong>{lifecycleConnectionLabel}</strong>
              <p>{lifecycleConnectionMessage}</p>
            </div>
          </div>
          <div className="result-panel__stack">
            {moviesLoading ? (
              <div className="loading-state loading-state--compact">
                <span className="loading-state__orb" />
                <p>Loading encoding states...</p>
              </div>
            ) : movies.length > 0 ? movies.map((movie) => (
              <article key={movie.id} className="result-card">
                <h3>{movie.title}</h3>
                <p className="result-card__empty">{movie.status}{movie.failureReason ? ` - ${movie.failureReason}` : ""}</p>
                <div className="rendition-strip">
                  {EXPECTED_RENDITIONS.map((rendition) => {
                    const renditionStatus = renditionsByMovieId[movie.id]?.[rendition] ?? "pending";
                    return (
                      <span
                        key={`${movie.id}-${rendition}`}
                        className={`rendition-chip rendition-chip--${renditionStatus}`}
                      >
                        {rendition}
                      </span>
                    );
                  })}
                </div>
              </article>
            )) : (
              <div className="empty-state">
                <h3>No encoding records to display</h3>
                <p>Upload a movie to watch rendition progress and failure states show up here.</p>
              </div>
            )}
          </div>
        </section>
      </section>
    );
  }

  return (
    <section className={`page-stack ${streamingTransition ? "page-stack--streaming-enter" : ""}`.trim()}>
      <section className="glass-panel player-panel">
        <div className="section-heading">
          <p className="eyebrow">Playback</p>
          <h2>{selectedMovie?.title ?? "Stream preview"}</h2>
        </div>

        {streamingSuccess ? (
          <div className="intake-form__success" role="status">
            <span className="intake-form__success-dot" />
            <p>{streamingSuccess}</p>
          </div>
        ) : null}

        {streamingLoading ? (
          <div className="loading-state loading-state--compact">
            <span className="loading-state__orb" />
            <p>Preparing the playback session...</p>
          </div>
        ) : null}

        <HlsVideoPlayer src={streamingSession?.playbackUrl ?? null} posterTitle={selectedMovie?.title} />

        {streamingError ? (
          <div className="auth-form__alert" role="alert">
            <span className="auth-form__alert-dot" />
            <p>{streamingError}</p>
          </div>
        ) : null}

        {selectedMovie ? (
          <>
            <div className="player-panel__summary">
              <div>
                <p className="eyebrow">Now selected</p>
                <h3>{selectedMovie.title}</h3>
              </div>
              <p className="player-panel__summary-copy">{selectedMovie.description}</p>
            </div>

            <div className="video-player__quality video-player__quality--muted">
              <div className="video-player__quality-header">
                <div>
                  <span className="video-player__quality-label">Encoding renditions</span>
                  <strong>
                    {Object.values(renditionsByMovieId[selectedMovie.id] ?? {}).filter((status) => status === "ready").length} of {EXPECTED_RENDITIONS.length} ready
                  </strong>
                </div>
              </div>
              <div className="video-player__quality-options">
                {EXPECTED_RENDITIONS.map((rendition) => {
                  const renditionStatus = renditionsByMovieId[selectedMovie.id]?.[rendition] ?? "pending";
                  return (
                    <span
                      key={`${selectedMovie.id}-${rendition}`}
                      className={`quality-chip ${renditionStatus === "ready" ? "quality-chip--active" : renditionStatus === "failed" ? "quality-chip--failed" : ""}`}
                    >
                      {rendition}
                    </span>
                  );
                })}
              </div>
            </div>

            <div className="player-panel__meta">
              <div className="player-stat"><span>Status</span><strong>{selectedMovie.status}</strong></div>
              <div className="player-stat"><span>Created</span><strong>{new Date(selectedMovie.createdAt).toLocaleString()}</strong></div>
              <div className="player-stat"><span>Playlist key</span><strong>{selectedMovie.hlsMasterPlaylistKey ?? "Pending encoding"}</strong></div>
            </div>
          </>
        ) : (
          <div className="empty-state">
            <h3>No active stream selected</h3>
            <p>Choose a ready movie from the Movies page and start playback to preview the generated HLS stream here.</p>
          </div>
        )}
      </section>
    </section>
  );
}
