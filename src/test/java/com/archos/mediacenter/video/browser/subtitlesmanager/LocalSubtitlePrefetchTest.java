// Copyright 2026 Courville Software
// SPDX-License-Identifier: Apache-2.0
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.browser.subtitlesmanager;

import android.net.Uri;

import com.archos.filecorelibrary.MetaFile2;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import com.archos.filecorelibrary.FileUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, application = android.app.Application.class)
public class LocalSubtitlePrefetchTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void onlyNestedFilesNeedPrefetchForEitherLocalUriForm() throws Exception {
        File video = folder.newFile("Clip one.mp4");
        folder.newFile("Clip one.sami");
        folder.newFolder("Subs");
        folder.newFile("Subs/en.srt");
        for (Uri uri : new Uri[]{Uri.parse(video.getAbsolutePath()), Uri.fromFile(video)}) {
            List<MetaFile2> prefetch = SubtitleManager.getSubtitleListExcludingFirstLevelSubs(uri);
            assertEquals(1, prefetch.size());
            assertEquals("en.srt", prefetch.get(0).getName());
            assertEquals(2, SubtitleManager.getSubtitleList(uri).size());
        }
    }

    private List<String> subtitlesOf(File video) throws Exception {
        List<String> names = new ArrayList<>();
        for (MetaFile2 file : SubtitleManager.getSubtitleList(Uri.fromFile(video)))
            names.add(file.getName());
        Collections.sort(names);
        return names;
    }

    /** R409: a film whose name begins another's got that one's subtitles too, and "E1" those of "E10". */
    @Test
    public void anothersSubtitlesAreNotOffered() throws Exception {
        File one = folder.newFile("Harbour.mkv");
        File many = folder.newFile("Harbours.mkv");
        File second = folder.newFile("Harbour 2.mkv");
        for (String name : new String[]{"Harbour.srt", "Harbour.en.srt", "Harbour_by_someone.srt", "Harbours.srt",
                "Harbour 2.en.srt"})
            folder.newFile(name);
        assertEquals(List.of("Harbour.en.srt", "Harbour.srt", "Harbour_by_someone.srt"), subtitlesOf(one));
        assertEquals(List.of("Harbours.srt"), subtitlesOf(many));
        assertEquals(List.of("Harbour 2.en.srt"), subtitlesOf(second));
    }

    @Test
    public void inTheirFolderToo() throws Exception {
        File first = folder.newFile("Pier E1.mkv");
        File tenth = folder.newFile("Pier E10.mkv");
        File third = folder.newFile("Pier E3.mkv");
        folder.newFolder("Subs");
        folder.newFile("Subs/Pier E10.srt");
        folder.newFile("Subs/en.srt");
        assertEquals("only what has no video's name is left", List.of("en.srt"), subtitlesOf(first));
        assertEquals(List.of("Pier E10.srt"), subtitlesOf(tenth));
        assertEquals(List.of("en.srt"), subtitlesOf(third));
    }

    /** R408: a name with "#", "?" or "%" in it, in the player's form of the address and in the whole one. */
    @Test
    public void oddNamesHaveTheirSubtitles() throws Exception {
        folder.newFolder("Subs");
        for (String name : new String[]{"Pier #2", "Who Sailed?", "100% Proof", "50%25 Off"}) {
            File video = folder.newFile(name + ".mkv");
            folder.newFile("Subs/" + name + ".en.srt");
            Uri played = Uri.parse(FileUtils.escapeUriPathDelimiters(video.getPath()));
            for (Uri uri : new Uri[]{played, Uri.fromFile(video)}) {
                List<MetaFile2> found = SubtitleManager.getSubtitleList(uri);
                assertEquals(uri.toString(), 1, found.size());
                assertEquals(name + ".en.srt", found.get(0).getName());
            }
        }
    }
}
