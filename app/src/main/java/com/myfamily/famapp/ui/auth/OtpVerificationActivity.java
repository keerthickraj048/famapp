package com.myfamily.famapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.chat.ChatsActivity;
import com.myfamily.famapp.utils.NavigationHelper;

import java.util.concurrent.TimeUnit;

/**
 * OtpVerificationActivity: Handles Phone OTP verification and account finalization.
 */
public class OtpVerificationActivity extends AppCompatActivity {

    private static final String TAG = "OtpVerificationActivity";

    // UI Components
    private TextInputEditText otpEditText;
    private MaterialButton verifyButton;
    private TextView descriptionText;
    private TextView resendText;
    private TextView resendTimerText;
    private TextView backToRegisterText;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;

    // Data from Intent
    private String fullName;
    private String email;
    private String country;
    private String countryCode;
    private String phoneNumber;
    private String fullPhoneNumber;
    private String password;
    private String verificationId;
    private PhoneAuthProvider.ForceResendingToken resendToken;

    // Cooldown timer
    private CountDownTimer countDownTimer;
    private boolean isResendAvailable = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Get data from intent
        getIntentData();

        // Initialize views
        initializeViews();

        // Setup listeners
        setupListeners();

        // Start resend cooldown
        startResendTimer();
    }

    private void getIntentData() {
        Intent intent = getIntent();
        fullName = intent.getStringExtra("fullName");
        email = intent.getStringExtra("email");
        country = intent.getStringExtra("country");
        countryCode = intent.getStringExtra("countryCode");
        phoneNumber = intent.getStringExtra("phoneNumber");
        fullPhoneNumber = intent.getStringExtra("fullPhoneNumber");
        password = intent.getStringExtra("password");
        verificationId = intent.getStringExtra("verificationId");
        resendToken = intent.getParcelableExtra("resendToken");
    }

    private void initializeViews() {
        otpEditText = findViewById(R.id.otpEditText);
        verifyButton = findViewById(R.id.verifyOtpButton);
        descriptionText = findViewById(R.id.otpDescriptionText);
        resendText = findViewById(R.id.resendOtpText);
        resendTimerText = findViewById(R.id.resendTimerText);
        backToRegisterText = findViewById(R.id.backToRegisterText);

        descriptionText.setText("Enter the OTP sent to " + fullPhoneNumber);
    }

    private void setupListeners() {
        verifyButton.setOnClickListener(v -> verifyOtp());
        
        resendText.setOnClickListener(v -> {
            if (isResendAvailable) {
                resendOtp();
            }
        });

        backToRegisterText.setOnClickListener(v -> {
            onBackPressed();
        });
    }

    private void verifyOtp() {
        String code = otpEditText.getText().toString().trim();

        if (TextUtils.isEmpty(code) || code.length() < 6) {
            otpEditText.setError("Enter valid 6-digit OTP");
            return;
        }

        setLoadingState(true);

        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
        signInWithPhoneAuthCredential(credential);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Phone Auth sign in successful");
                        String uid = task.getResult().getUser().getUid();
                        saveUserToDatabase(uid);
                    } else {
                        Log.e(TAG, "Phone Auth sign in failed", task.getException());
                        setLoadingState(false);
                        Toast.makeText(this, "Invalid OTP. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void saveUserToDatabase(String uid) {
        UserModel user = new UserModel();
        user.setUid(uid);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setEmailLowercase(email.toLowerCase());
        user.setCountry(country);
        user.setCountryCode(countryCode);
        user.setPhoneNumber(fullPhoneNumber);
        user.setPhoneNumberNormalized(fullPhoneNumber.replaceAll("[\\\\+\\\\-\\\\s]", ""));
        user.setPhoneVerified(true);
        user.setEmailVerified(false);
        user.setAccountStatus("ACTIVE");
        user.setAuthProvider("PHONE");
        user.setPassword(password); // Stored per user request
        user.setCreatedAt(System.currentTimeMillis());
        user.setUpdatedAt(System.currentTimeMillis());
        user.setRole("member");
        user.setFamilyId("");

        databaseReference.child("users").child(uid).setValue(user)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "User profile saved successfully");
                        Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                        navigateToChats();
                    } else {
                        Log.e(TAG, "Failed to save user profile", task.getException());
                        setLoadingState(false);
                        Toast.makeText(this, "Profile save failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void resendOtp() {
        setLoadingState(true);
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(fullPhoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        signInWithPhoneAuthCredential(credential);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        setLoadingState(false);
                        Toast.makeText(OtpVerificationActivity.this, "Resend failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCodeSent(@NonNull String vid, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        verificationId = vid;
                        resendToken = token;
                        setLoadingState(false);
                        Toast.makeText(OtpVerificationActivity.this, "OTP sent again", Toast.LENGTH_SHORT).show();
                        startResendTimer();
                    }
                })
                .setForceResendingToken(resendToken)
                .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void startResendTimer() {
        isResendAvailable = false;
        resendText.setTextColor(getResources().getColor(R.color.text_hint));
        resendTimerText.setVisibility(View.VISIBLE);

        countDownTimer = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                resendTimerText.setText("Resend in " + (millisUntilFinished / 1000) + "s");
            }

            @Override
            public void onFinish() {
                isResendAvailable = true;
                resendText.setTextColor(getResources().getColor(R.color.primary));
                resendTimerText.setVisibility(View.GONE);
            }
        }.start();
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            verifyButton.setEnabled(false);
            verifyButton.setText("Verifying...");
        } else {
            verifyButton.setEnabled(true);
            verifyButton.setText("Verify OTP");
        }
    }

    private void navigateToChats() {
        Intent intent = new Intent(this, ChatsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
