import Shared
import SwiftUI

/// The account's photo: one picked and not uploaded yet, the remote one, or the name's initials. Fills the frame its
/// parent gives it; the parent clips it to its shape.
struct ProfileAvatarPhoto: View {
    let profile: UserProfile?
    let initialsFont: Font
    /// Decodes a picked photo once per photo, not on every body run: a new profile state keeps the same bytes.
    @State private var photoDecoder = EncodedPhotoDecoder()

    var body: some View {
        if let image = photoDecoder.image(for: pendingPhotoBytes, onFailure: {}) {
            Image(platformImage: image)
                .resizable()
                .scaledToFill()
        } else if let profile,
                  let url = NativeAvatar.shared.getPhotoUrl(avatar: profile.avatar).flatMap(URL.init(string:)) {
            AsyncImage(url: url) { phase in
                if let image = phase.image {
                    image
                        .resizable()
                        .scaledToFill()
                } else {
                    initials
                }
            }
        } else {
            initials
        }
    }

    /// The photo picked and not uploaded yet, as encoded bytes.
    private var pendingPhotoBytes: KotlinByteArray? {
        (profile?.avatar as? AvatarSourcePending)?.bytes
    }

    private var initials: some View {
        let letters = (profile?.displayNameOrNull ?? "")
            .split(separator: " ")
            .prefix(2)
            .compactMap(\.first)
        // Neutral, like a contact without a photo: the accent is for what can be tapped.
        return ZStack {
            Circle().fill(.fill.tertiary)
            if letters.isEmpty {
                Image(systemName: "person.fill")
                    .font(initialsFont)
                    .foregroundStyle(.secondary)
            } else {
                Text(String(letters).uppercased())
                    .font(initialsFont.weight(.semibold))
                    .foregroundStyle(.primary)
            }
        }
    }
}
