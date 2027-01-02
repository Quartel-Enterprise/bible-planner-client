import Foundation

/// The segments a cover's file names with its markers. They touch: going on from one to the next never jumps.
enum CoverSegment: String {
    /// Before the finale was seen, repeated.
    case loop
    /// Once, when the book is finished in front of the person.
    case finale
    /// After the finale was seen, repeated.
    case finished
}

/// What a cover plays.
enum CoverPlayback {
    /// The scene before the finale: a book not finished, one whose finale wasn't seen yet, and a series.
    case loop
    /// The finale's moment: the color reaches the top, the loop runs to its end, the finale plays once and `finished`
    /// repeats after it.
    case finale
    /// The scene after the finale.
    case finished

    /// What a book's cover plays where its finale can. The finale goes on past its end until the shared state has it as
    /// seen, so the cover never goes back to the scene before it.
    init(isFinalePlaying: Bool, isFinaleVisible: Bool) {
        self = isFinalePlaying ? .finale : isFinaleVisible ? .finished : .loop
    }

    /// The segment whose first frame stands for the cover where nothing moves.
    var stillSegment: CoverSegment {
        switch self {
        case .loop: .loop
        case .finale, .finished: .finished
        }
    }
}
