package com.archos.mediacenter.video.people;

/** New videos in this folder become a user's, or get a tag, by themselves (USERS_TAGS.md › Folder rules). */
public final class FolderRule
{
    public final long id;
    /** The folder's address, ending in a slash. */
    public final String folder;
    /** Its own name ("Garden Wars") and where it is ("Media Drive › TV Shows"). */
    public final String name;
    public final String place;
    /** One of the two; the other is 0. */
    public final long user;
    public final long tag;

    FolderRule(long id, String folder, String name, String place, long user, long tag)
    {
        this.id = id;
        this.folder = folder;
        this.name = name;
        this.place = place;
        this.user = user;
        this.tag = tag;
    }

    public boolean holds(String path)
    {
        return path != null && path.startsWith(folder);
    }
}
