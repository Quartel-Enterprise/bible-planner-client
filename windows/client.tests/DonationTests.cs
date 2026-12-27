using BiblePlanner.Client.Donation;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class DonationTests
{
    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Names_every_way_to_give_in_every_language(string locale)
    {
        var strings = Recorder.Texts(locale).Strings;
        var sections = Enum.GetValues<DonationSection>().Select(kind => new DonationSectionState(kind, false, [])).ToArray();
        var addresses = Enum.GetValues<DonationType>().Select(type => new DonationAddressState(type, "an-address")).ToArray();

        Assert.Equal(sections.Length, sections.Select(section => section.Title(strings)).Distinct().Count());
        Assert.All(sections, section => Assert.NotEqual("", section.Description(strings)));
        Assert.Equal(addresses.Length, addresses.Select(address => address.Title(strings)).Distinct().Count());
        foreach (var name in new[] { "donation_title", "donation_description", "donation_address_copied", "donation_pix_qr_code", "pix_qr_title", "pix_qr_instruction" })
            Assert.NotEqual("", strings.Get(name));
    }
}
