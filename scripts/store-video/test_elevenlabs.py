"""python3 -m unittest discover -s scripts/store-video"""
import unittest
from pathlib import Path

import elevenlabs

VOICE = {"id": "voice", "model": "model", "languageCode": "pt", "stability": 0.5, "similarity": 0.75}
LINES = ["Primeira.", "Segunda?", "Terceira."]


class LineRequestTest(unittest.TestCase):
    def test_a_line_is_read_between_its_neighbours(self):
        request = elevenlabs.line_request(VOICE, LINES, 2)
        self.assertEqual(("Segunda?", "Primeira.", "Terceira."),
                         (request["text"], request["previous_text"], request["next_text"]))

    def test_the_first_and_last_lines_have_one_neighbour(self):
        self.assertIsNone(elevenlabs.line_request(VOICE, LINES, 1)["previous_text"])
        self.assertIsNone(elevenlabs.line_request(VOICE, LINES, 3)["next_text"])


class TakeFileTest(unittest.TestCase):
    def file(self, voice=VOICE, lines=LINES, take=1):
        return elevenlabs.take_file(Path("base"), voice, lines, take, 1)

    def test_the_same_request_is_the_same_file(self):
        self.assertEqual(self.file(), self.file())

    def test_another_voice_take_or_line_is_another_file(self):
        others = {self.file(voice={**VOICE, "id": "other"}), self.file(take=2), self.file(lines=["Outra.", *LINES[1:]])}
        self.assertEqual(3, len(others - {self.file()}))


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
