"""python3 -m unittest discover -s scripts/store-video"""
import unittest
from pathlib import Path

import elevenlabs

VOICE = {"id": "voice", "model": "model", "languageCode": "pt", "stability": 0.5, "similarity": 0.75}
LINES = ["Primeira.", "Segunda?", "Terceira."]


class ScriptRequestTest(unittest.TestCase):
    def test_the_lines_are_read_in_one_go(self):
        self.assertEqual("Primeira. Segunda? Terceira.", elevenlabs.script_request(VOICE, LINES)["text"])


class TakeFileTest(unittest.TestCase):
    def file(self, voice=VOICE, lines=LINES, take=1):
        return elevenlabs.take_file(Path("base"), voice, lines, take)

    def test_the_same_request_is_the_same_file(self):
        self.assertEqual(self.file(), self.file())

    def test_another_voice_take_or_line_is_another_file(self):
        others = {self.file(voice={**VOICE, "id": "other"}), self.file(take=2), self.file(lines=["Outra.", *LINES[1:]])}
        self.assertEqual(3, len(others - {self.file()}))


class LineStartsTest(unittest.TestCase):
    def test_each_line_after_the_first_starts_at_its_first_character(self):
        alignment = {"characters": list("Oi. Tu? Eu."), "character_start_times_seconds": list(range(11))}
        self.assertEqual([4, 8], elevenlabs.line_starts(["Oi.", "Tu?", "Eu."], alignment))

    def test_the_timestamps_of_another_text_are_refused(self):
        alignment = {"characters": list("Oi."), "character_start_times_seconds": [0, 1, 2]}
        with self.assertRaisesRegex(SystemExit, "another text"):
            elevenlabs.line_starts(["Oi.", "Tu?"], alignment)


class CutsTest(unittest.TestCase):
    def test_lines_are_cut_at_the_pause_before_the_next_one_and_not_at_those_inside_them(self):
        cuts = elevenlabs.cuts([4.0], [(1.0, 1.5), (3.5, 3.9), (6.0, 6.5)], 8)
        self.assertEqual([(0, 3.6), (3.8, 8)], [(round(start, 3), round(end, 3)) for start, end in cuts])

    def test_a_short_pause_is_shared_without_overlapping(self):
        (_, end), (start, _) = elevenlabs.cuts([4.0], [(3.8, 3.96)], 8)
        self.assertAlmostEqual(end, start)

    def test_lines_read_without_a_pause_are_refused(self):
        with self.assertRaisesRegex(SystemExit, "lines 1 and 2"):
            elevenlabs.cuts([4.0], [(1.0, 1.5)], 8)


class LinesFitTest(unittest.TestCase):
    CONFIG = {
        "shots": [{"steps": [{"kind": "play", "from": 0.5, "to": 1.5}, {"kind": "freeze", "seconds": 2}]}],
        "endSeconds": 3,
    }

    def test_lines_inside_their_shots_pass(self):
        elevenlabs.check_lines_fit("pt-BR", self.CONFIG, [2.75, 2.5])

    def test_a_line_longer_than_its_shot_is_refused(self):
        with self.assertRaisesRegex(SystemExit, "line 1"):
            elevenlabs.check_lines_fit("pt-BR", self.CONFIG, [2.8, 2.5])

    def test_the_end_cards_line_starts_later(self):
        with self.assertRaisesRegex(SystemExit, "line 2"):
            elevenlabs.check_lines_fit("pt-BR", self.CONFIG, [2, 2.6])


if __name__ == "__main__":
    unittest.main()
