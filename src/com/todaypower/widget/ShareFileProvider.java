package com.todaypower.widget;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** 只读的小型文件通道：把缓存目录 share/ 下生成的用电小结图片分享给微信 / QQ / 微博等应用。 */
public class ShareFileProvider extends ContentProvider {
    public static final String AUTHORITY = "com.todaypower.widget.sharefile";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return "image/png";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (getContext() == null) throw new FileNotFoundException("no context");
        File base = new File(getContext().getCacheDir(), "share");
        String name = uri.getLastPathSegment();
        if (name == null) name = "summary.png";
        name = new File(name).getName();
        File target = new File(base, name);
        try {
            String basePath = base.getCanonicalPath();
            String targetPath = target.getCanonicalPath();
            if (!targetPath.startsWith(basePath + File.separator)) {
                throw new FileNotFoundException("outside share dir");
            }
        } catch (java.io.IOException e) {
            throw new FileNotFoundException("bad path");
        }
        return ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
