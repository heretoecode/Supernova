// Copyright 2017 Archos SA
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

package com.archos.mediacenter.video.utils;


import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.net.Uri;
import android.util.Log;


import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.R;

import java.util.Arrays;
import java.util.List;


/** Provides video and subtitle file, format, language and library timestamp utilities. */
public class VideoUtils {
    private final static String TAG = "VideoUtils";
    private final static boolean DBG = false;

    // Available view modes (values must be powers of 2)
    public static final int VIEW_MODE_LIST    = 1;
    public static final int VIEW_MODE_GRID    = 1 << 1;
    public static final int VIEW_MODE_DETAILS = 1 << 2;

    private static final String[] VIDEO_MIME_TYPES_ARRAY = {"video/"};

    // keep in sync with com.archos.mediaprovider.ArchosMediaFile
    private static final String[] SUBTITLES_ARRAY = { "srt", "smi", "sami", "ssa", "ass", "srr", "idx", "sub", "mpl", "txt", "vtt", "sup"};
    private static final List<String> SUBTITLES_ARRAYLIST = Arrays.asList(SUBTITLES_ARRAY);

    public static List<String> getSubtitleExtensions() {
    	return SUBTITLES_ARRAYLIST;
    }

    public static String getSubtitleFormatLabel(Context context, int format) {
        if (context == null) {
            return "";
        }
        String[] subtitlesTypes = context.getResources().getStringArray(R.array.subtitles_types);
        if (format >= 0 && format < subtitlesTypes.length) {
            return subtitlesTypes[format];
        }
        Log.e(TAG, "getSubtitleFormatLabel: subtitle format index out of bounds: " + format);
        return context.getResources().getString(R.string.unknown_track_name);
    }

    public static final int AV_DISPOSITION_DEFAULT           = 0x0001;
    public static final int AV_DISPOSITION_DUB               = 0x0002;
    public static final int AV_DISPOSITION_ORIGINAL          = 0x0004;
    public static final int AV_DISPOSITION_COMMENT           = 0x0008;
    public static final int AV_DISPOSITION_LYRICS            = 0x0010;
    public static final int AV_DISPOSITION_KARAOKE           = 0x0020;
    public static final int AV_DISPOSITION_FORCED            = 0x0040;
    public static final int AV_DISPOSITION_HEARING_IMPAIRED  = 0x0080;
    public static final int AV_DISPOSITION_VISUAL_IMPAIRED   = 0x0100;
    public static final int AV_DISPOSITION_CAPTIONS           = 0x10000;
    public static final int AV_DISPOSITION_DESCRIPTIONS       = 0x20000;

    public static String getTrackDispositionLabel(Context context, int disposition, boolean isAudio) {
        if (context == null || disposition == 0 || disposition == AV_DISPOSITION_DEFAULT) {
            return "";
        }
        if ((disposition & AV_DISPOSITION_HEARING_IMPAIRED) != 0)
            return context.getString(R.string.subs_HI);
        if ((disposition & AV_DISPOSITION_VISUAL_IMPAIRED) != 0)
            return context.getString(isAudio ? R.string.s_audio_description : R.string.s_visual_impaired);
        if ((disposition & AV_DISPOSITION_CAPTIONS) != 0)
            return context.getString(R.string.subs_SDH);
        if ((disposition & AV_DISPOSITION_DESCRIPTIONS) != 0)
            return context.getString(R.string.s_descriptions);
        if ((disposition & AV_DISPOSITION_FORCED) != 0)
            return context.getString(R.string.s_forced);
        if ((disposition & AV_DISPOSITION_ORIGINAL) != 0)
            return context.getString(R.string.s_original);
        if ((disposition & AV_DISPOSITION_DUB) != 0)
            return context.getString(isAudio ? R.string.s_dubbed : R.string.s_translated);
        if ((disposition & AV_DISPOSITION_COMMENT) != 0)
            return context.getString(R.string.s_commentary);
        if ((disposition & AV_DISPOSITION_LYRICS) != 0)
            return context.getString(R.string.s_lyrics);
        if ((disposition & AV_DISPOSITION_KARAOKE) != 0)
            return context.getString(R.string.s_karaoke);

        return "";
    }

    @SuppressLint("DiscouragedApi")
    static public CharSequence getLanguageString(Context context, CharSequence name) {
        final Resources resources = context.getResources();
        CharSequence lang;

        if(name==null)
            return resources.getText(R.string.unknown_track_name);
        int resId = resources.getIdentifier((String) name, "string", context.getPackageName());
        try {
            lang = resources.getText(resId);
        } catch (Resources.NotFoundException e) {
            lang = name;
        }
        return lang;
    }

    /**
     * Build a filepath compatible with MediaLib from Uri
     * Not compatible with Uris like "content://" (will return null)
     * @param uri
     * @return path
     */
    public static String getMediaLibCompatibleFilepathFromUri(Uri uri) {
        if (uri == null) return null;
        String filePath;
        if ("content".equals(uri.getScheme())) {
            filePath = uri.toString();
        }
        else if ("file".equals(uri.getScheme())) {
            // in the local file case we want no leading "file" scheme
            filePath = uri.getPath();
        }
        else {
            // In other cases (smb, etc.) we need the full Uri, scheme included
            filePath = uri.toString();
        }
        return filePath;
    }

    /**
     * Build an Uri from the path stored in the MediaLib
     * @param path
     * @return
     */
    public static Uri getFileUriFromMediaLibPath(String path) {
        if (path == null) return null;
        if (path.startsWith("/")) {
            // local file, need to add the scheme (file scheme not stored in MediaDb)
            return Uri.parse("file://" + com.archos.filecorelibrary.FileUtils.escapeUriPathDelimiters(path));
        }
        else {
            // for smb (and others?) the scheme is stored in the path
            return Uri.parse(path);
        }
    }

    // provide path for file like content://com.archos.media/external/video/media/51
    public static String getFileUriStringFromContentUri(Context context, String path) {
        if (path == null) return null;
        Uri mPath = Uri.parse(path);
        if (mPath.getScheme() != null && mPath.getScheme().equals("content")) {
            int id = 0;
            try {
                id = Integer.parseInt(FileUtils.getName(mPath));
                ContentResolver cr = context.getContentResolver();
                VideoDbInfo videoDbInfo = VideoDbInfo.fromId(cr, id);
                if (DBG) Log.d(TAG, "getFileUriFromContentUri content translated from " + mPath + " to " + ((videoDbInfo != null) ? videoDbInfo.uri : null));
                if (videoDbInfo !=null && videoDbInfo.uri != null)
                    return videoDbInfo.uri.toString();
                else {
                    Log.w(TAG, "getFileUriFromContentUri: videoDbInfo is null for " + path);
                    return null;
                }
            } catch (NumberFormatException e) {
                id = -1;
                return null;
            }
        } else {
            return null;
        }
    }
}
