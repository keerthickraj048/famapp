package com.myfamily.famapp.ui.chat;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;

public class MyQrCodeActivity extends AppCompatActivity {

    private ImageView qrCodeImageView;
    private TextView userNameText, userEmailText;
    private MaterialButton backButton;
    private DatabaseReference databaseReference;
    private String currentUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_qr_code);

        qrCodeImageView = findViewById(R.id.qrCodeImageView);
        userNameText = findViewById(R.id.userNameText);
        userEmailText = findViewById(R.id.userEmailText);
        backButton = findViewById(R.id.backButton);

        currentUid = FirebaseAuth.getInstance().getUid();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        if (currentUid == null) {
            finish();
            return;
        }

        backButton.setOnClickListener(v -> finish());

        loadUserData();
        generateQrCode();
    }

    private void loadUserData() {
        databaseReference.child("users").child(currentUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    userNameText.setText(user.getFullName());
                    userEmailText.setText(user.getEmail());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Ignore error for now
            }
        });
    }
    private void generateQrCode() {
        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            // Prefix UID for unique identification in our app
            String qrData = "famapp_user:" + currentUid;
            Bitmap bitmap = barcodeEncoder.encodeBitmap(qrData, BarcodeFormat.QR_CODE, 600, 600);
            qrCodeImageView.setImageBitmap(bitmap);
        } catch (Exception e) {
            Toast.makeText(this, "Failed to generate QR code", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }
}
