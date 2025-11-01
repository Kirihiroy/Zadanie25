package com.example.zadanie25;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.zadanie25.R;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int REQUEST_CAMERA_PERMISSION = 100;

    private String currentPhotoPath;
    private ImageView[] imageViews;
    private List<File> photoFiles = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Инициализация всех 8 ImageView
        imageViews = new ImageView[]{
                findViewById(R.id.imageView1),
                findViewById(R.id.imageView2),
                findViewById(R.id.imageView3),
                findViewById(R.id.imageView4),
                findViewById(R.id.imageView5),
                findViewById(R.id.imageView6),
                findViewById(R.id.imageView7),
                findViewById(R.id.imageView8)
        };

        Button btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnTakePhoto.setOnClickListener(v -> checkPermissionsAndOpenCamera());

        // Загрузка существующих фото
        loadExistingPhotos();
    }

    private void checkPermissionsAndOpenCamera() {
        // Проверяем разрешения
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {

            // Запрашиваем разрешения
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.CAMERA,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            Manifest.permission.READ_EXTERNAL_STORAGE
                    },
                    REQUEST_CAMERA_PERMISSION);
        } else {
            // Разрешения уже есть, открываем камеру
            dispatchTakePictureIntent();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Разрешения получены, открываем камеру
                dispatchTakePictureIntent();
            } else {
                Toast.makeText(this, "Разрешения необходимы для работы камеры", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void dispatchTakePictureIntent() {
        try {
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

            // Проверяем, есть ли приложение камеры
            if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
                File photoFile = createImageFile();
                if (photoFile != null) {
                    Uri photoURI = FileProvider.getUriForFile(this,
                            "com.example.cameragallery.fileprovider",
                            photoFile);
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
                }
            } else {
                Toast.makeText(this, "Приложение камеры не найдено", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";

        // Создаем папку Pictures если её нет
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (!storageDir.exists()) {
            storageDir.mkdirs();
        }

        File image = File.createTempFile(
                imageFileName,
                ".jpg",
                storageDir
        );

        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_IMAGE_CAPTURE) {
            if (resultCode == RESULT_OK) {
                // Добавляем новое фото в список
                File newPhoto = new File(currentPhotoPath);
                if (newPhoto.exists()) {
                    photoFiles.add(0, newPhoto); // Добавляем в начало

                    // Ограничиваем список 8 элементами
                    if (photoFiles.size() > 8) {
                        photoFiles = new ArrayList<>(photoFiles.subList(0, 8));
                    }

                    // Обновляем отображение
                    updatePhotoGallery();

                    Toast.makeText(this, "Фото сохранено!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Файл фото не найден", Toast.LENGTH_SHORT).show();
                }
            } else if (resultCode == RESULT_CANCELED) {
                Toast.makeText(this, "Съемка отменена", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Ошибка при съемке фото", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadExistingPhotos() {
        try {
            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (storageDir != null && storageDir.exists()) {
                File[] files = storageDir.listFiles((dir, name) ->
                        name.toLowerCase().endsWith(".jpg") || name.toLowerCase().endsWith(".jpeg"));

                if (files != null && files.length > 0) {
                    photoFiles.clear();
                    // Сортируем по дате изменения (новые сначала)
                    List<File> fileList = new ArrayList<>();
                    Collections.addAll(fileList, files);
                    Collections.sort(fileList, (f1, f2) ->
                            Long.compare(f2.lastModified(), f1.lastModified()));

                    // Берем последние 8 файлов
                    for (int i = 0; i < Math.min(8, fileList.size()); i++) {
                        photoFiles.add(fileList.get(i));
                    }

                    updatePhotoGallery();
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка загрузки фото: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updatePhotoGallery() {
        runOnUiThread(() -> {
            for (int i = 0; i < imageViews.length; i++) {
                if (i < photoFiles.size()) {
                    try {
                        // Загружаем и отображаем фото с уменьшением размера для оптимизации
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = 4; // Уменьшаем размер в 4 раза для экономии памяти

                        Bitmap bitmap = BitmapFactory.decodeFile(photoFiles.get(i).getAbsolutePath(), options);
                        if (bitmap != null) {
                            imageViews[i].setImageBitmap(bitmap);
                        } else {
                            imageViews[i].setImageResource(android.R.color.darker_gray);
                        }
                    } catch (Exception e) {
                        imageViews[i].setImageResource(android.R.color.darker_gray);
                    }
                } else {
                    // Очищаем ImageView если фото нет
                    imageViews[i].setImageResource(android.R.color.darker_gray);
                }
            }
        });
    }
}