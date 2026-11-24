package com.antigravity.imgbbuploader.data.local;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.antigravity.imgbbuploader.data.model.UploadedImage;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class ImageDao_Impl implements ImageDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<UploadedImage> __insertionAdapterOfUploadedImage;

  private final EntityDeletionOrUpdateAdapter<UploadedImage> __deletionAdapterOfUploadedImage;

  private final SharedSQLiteStatement __preparedStmtOfClearAll;

  public ImageDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfUploadedImage = new EntityInsertionAdapter<UploadedImage>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `uploaded_images` (`id`,`remoteId`,`url`,`viewerUrl`,`deleteUrl`,`thumbUrl`,`title`,`uploadTimestamp`,`expirationSeconds`,`localUri`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final UploadedImage entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getRemoteId());
        statement.bindString(3, entity.getUrl());
        if (entity.getViewerUrl() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getViewerUrl());
        }
        if (entity.getDeleteUrl() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getDeleteUrl());
        }
        if (entity.getThumbUrl() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getThumbUrl());
        }
        if (entity.getTitle() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getTitle());
        }
        statement.bindLong(8, entity.getUploadTimestamp());
        statement.bindLong(9, entity.getExpirationSeconds());
        if (entity.getLocalUri() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getLocalUri());
        }
      }
    };
    this.__deletionAdapterOfUploadedImage = new EntityDeletionOrUpdateAdapter<UploadedImage>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `uploaded_images` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final UploadedImage entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__preparedStmtOfClearAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM uploaded_images";
        return _query;
      }
    };
  }

  @Override
  public Object insertImages(final List<UploadedImage> images,
      final Continuation<? super List<Long>> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<List<Long>>() {
      @Override
      @NonNull
      public List<Long> call() throws Exception {
        __db.beginTransaction();
        try {
          final List<Long> _result = __insertionAdapterOfUploadedImage.insertAndReturnIdsList(images);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertImage(final UploadedImage image,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfUploadedImage.insertAndReturnId(image);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteImage(final UploadedImage image,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfUploadedImage.handle(image);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object clearAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfClearAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<UploadedImage>> getAllImages() {
    final String _sql = "SELECT * FROM uploaded_images ORDER BY uploadTimestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"uploaded_images"}, new Callable<List<UploadedImage>>() {
      @Override
      @NonNull
      public List<UploadedImage> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRemoteId = CursorUtil.getColumnIndexOrThrow(_cursor, "remoteId");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfViewerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "viewerUrl");
          final int _cursorIndexOfDeleteUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "deleteUrl");
          final int _cursorIndexOfThumbUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbUrl");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfUploadTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "uploadTimestamp");
          final int _cursorIndexOfExpirationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationSeconds");
          final int _cursorIndexOfLocalUri = CursorUtil.getColumnIndexOrThrow(_cursor, "localUri");
          final List<UploadedImage> _result = new ArrayList<UploadedImage>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final UploadedImage _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpRemoteId;
            _tmpRemoteId = _cursor.getString(_cursorIndexOfRemoteId);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpViewerUrl;
            if (_cursor.isNull(_cursorIndexOfViewerUrl)) {
              _tmpViewerUrl = null;
            } else {
              _tmpViewerUrl = _cursor.getString(_cursorIndexOfViewerUrl);
            }
            final String _tmpDeleteUrl;
            if (_cursor.isNull(_cursorIndexOfDeleteUrl)) {
              _tmpDeleteUrl = null;
            } else {
              _tmpDeleteUrl = _cursor.getString(_cursorIndexOfDeleteUrl);
            }
            final String _tmpThumbUrl;
            if (_cursor.isNull(_cursorIndexOfThumbUrl)) {
              _tmpThumbUrl = null;
            } else {
              _tmpThumbUrl = _cursor.getString(_cursorIndexOfThumbUrl);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final long _tmpUploadTimestamp;
            _tmpUploadTimestamp = _cursor.getLong(_cursorIndexOfUploadTimestamp);
            final long _tmpExpirationSeconds;
            _tmpExpirationSeconds = _cursor.getLong(_cursorIndexOfExpirationSeconds);
            final String _tmpLocalUri;
            if (_cursor.isNull(_cursorIndexOfLocalUri)) {
              _tmpLocalUri = null;
            } else {
              _tmpLocalUri = _cursor.getString(_cursorIndexOfLocalUri);
            }
            _item = new UploadedImage(_tmpId,_tmpRemoteId,_tmpUrl,_tmpViewerUrl,_tmpDeleteUrl,_tmpThumbUrl,_tmpTitle,_tmpUploadTimestamp,_tmpExpirationSeconds,_tmpLocalUri);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object deleteImagesByIds(final List<Long> ids,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("DELETE FROM uploaded_images WHERE id IN (");
        final int _inputSize = ids.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        for (long _item : ids) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
