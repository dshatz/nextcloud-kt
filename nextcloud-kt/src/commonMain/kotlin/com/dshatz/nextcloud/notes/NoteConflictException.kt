package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.http.NextcloudException

/** The note changed on the server since it was loaded; [serverNote] is its current state. */
public class NoteConflictException(public val serverNote: Note) : NextcloudException.Conflict()
