using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>What covers the picture: the episode loading, one that failed, stopped or ended, or its audio alone.</summary>
/// <param name="Accept">What the main button says, empty for none; Dismiss is the other one's.</param>
public sealed record PlayerCover(
    bool IsLoading,
    string Kicker,
    string Title,
    string Body,
    string Accept,
    string Dismiss,
    object? OnAccept,
    object? OnDismiss)
{
    /// <summary>Null when the picture has nothing over it.</summary>
    public static PlayerCover? From(EpisodePlayerState? state, AppStrings strings) => state switch
    {
        { Stopped: { } stopped } => new PlayerCover(
            false,
            "",
            stopped.Title ?? EpisodeTexts.PlaceOf(stopped.BookName, stopped.EpisodeNumber, strings),
            strings.Get("episode_player_stopped"),
            strings.Get("episode_player_play"),
            "",
            EpisodePlayerEvents.Retry,
            null),
        { Loaded: { } loaded } => FromLoaded(loaded, strings),
        _ => Loading(strings),
    };

    private static PlayerCover? FromLoaded(LoadedEpisodePlayerState state, AppStrings strings) => state switch
    {
        { Status: EpisodePlayerStatus.LOADING, HasPicture: false } => Loading(strings),
        { Status: EpisodePlayerStatus.FAILED } => new PlayerCover(
            false,
            "",
            strings.Get(state.IsOffline ? "episode_player_offline_title" : "episode_player_failed_title"),
            strings.Get(state.IsOffline ? "episode_player_offline_body" : "episode_player_failed_body"),
            strings.Get("episode_player_retry"),
            "",
            EpisodePlayerEvents.Retry,
            null),
        { Status: EpisodePlayerStatus.ENDED } => Ended(state, strings),
        { IsAudioOnly: true } => new PlayerCover(
            false,
            "",
            strings.Get("episode_player_audio_only"),
            "",
            "",
            strings.Get("episode_player_back_to_video"),
            null,
            EpisodePlayerEvents.SetAudioOnly(false)),
        _ => null,
    };

    private static PlayerCover Loading(AppStrings strings) =>
        new(true, "", "", strings.Get("episode_player_loading"), "", "", null, null);

    // A Pro one only says so once it is asked for, as there is no paywall yet.
    private static PlayerCover Ended(LoadedEpisodePlayerState state, AppStrings strings)
    {
        var again = strings.Get("episode_listen_again");
        if (state.Next is not { } next)
        {
            var finished = strings.Get("episode_player_finished");
            return new PlayerCover(false, "", finished, "", again, "", EpisodePlayerEvents.Replay, null);
        }
        var isCounting = state.CountdownSeconds is not null && !next.IsLocked;
        return new PlayerCover(
            false,
            next.IsLocked ? strings.Get("episode_player_next_pro", next.Number)
                : isCounting ? strings.Get("episode_player_next_countdown", next.Number, state.CountdownSeconds!)
                : strings.Get("episode_player_episode", next.Number),
            strings.Get("episode_player_next_title", next.Title),
            "",
            strings.Get(next.IsLocked ? "episode_player_see_pro" : "episode_player_listen_now"),
            isCounting ? strings.Get("episode_player_cancel") : again,
            EpisodePlayerEvents.NextEpisode,
            isCounting ? EpisodePlayerEvents.CancelCountdown : EpisodePlayerEvents.Replay);
    }
}
