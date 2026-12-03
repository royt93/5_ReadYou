# -*- coding: utf-8 -*-
import unittest

from back_scenarios import Phone, classify, top_left_clickable

SETTINGS = {"Settings", "Privacy & Security", "Accounts", "VIP", "Local Sync"}
PRIVACY = {"Privacy & Security", "DNS-over-HTTPS, URL cleaner"}
ACCOUNTS = {"Accounts", "Local, FreshRSS", "Add account"}
FEEDS = {"RSS Hub", "All", "Feeds"}


class ClassifyTest(unittest.TestCase):
    def test_settings_is_told_apart_from_privacy_and_accounts(self):
        self.assertEqual("settings", classify("MainActivity", SETTINGS))
        self.assertEqual("privacy", classify("MainActivity", PRIVACY))
        self.assertEqual("accounts", classify("MainActivity", ACCOUNTS))

    def test_feeds_is_the_fallback(self):
        self.assertEqual("feeds", classify("MainActivity", FEEDS))

    def test_ad_and_launcher_are_not_app_screens(self):
        self.assertEqual("AD", classify("AdActivity", set()))
        self.assertEqual("HOME", classify("QuickstepLauncher", set()))


class TopLeftTest(unittest.TestCase):
    FEEDS_TREE = ('<node clickable="true" bounds="[48,648][1032,915]"/>'
                  '<node clickable="true" bounds="[195,132][480,276]"/>'
                  '<node clickable="true" bounds="[12,132][156,276]"/>')

    def test_the_leftmost_top_bar_node_is_chosen_not_a_card_below(self):
        self.assertEqual((84, 204), top_left_clickable(self.FEEDS_TREE))

    def test_no_top_bar_node_gives_none(self):
        self.assertIsNone(top_left_clickable('<node clickable="true" bounds="[48,648][1032,915]"/>'))


class TreeParsingTest(unittest.TestCase):
    XML = ('<node text="Privacy &amp; Security" content-desc="" bounds="[48,900][1032,1000]"/>'
           '<node text="" content-desc="Back" bounds="[12,132][156,276]"/>')

    def test_an_escaped_ampersand_label_is_found_and_centered(self):
        self.assertEqual((540, 950), Phone("x").center_of("Privacy & Security", self.XML))

    def test_a_content_description_is_found(self):
        self.assertEqual((84, 204), Phone("x").center_of("Back", self.XML))

    def test_a_missing_label_gives_none(self):
        self.assertIsNone(Phone("x").center_of("Nope", self.XML))


if __name__ == "__main__":
    unittest.main()
