package com.myfamily.famapp.ui.auth;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import android.util.Log;

/**
 * RegisterActivity: Redesigned for Phone OTP verification flow.
 */
public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";

    // UI Components
    private TextInputEditText nameEditText;
    private TextInputEditText emailEditText;
    private AutoCompleteTextView countryAutoComplete;
    private TextInputEditText countryCodeEditText;
    private TextInputEditText phoneEditText;
    private TextInputEditText passwordEditText;
    private TextInputEditText confirmPasswordEditText;
    private MaterialButton registerButton;
    private TextView loginTextView;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersReference;

    // Country Data
    private String[] countries = {"India", "United States", "United Kingdom", "United Arab Emirates", "Singapore", "Australia", "Canada"};
    private Map<String, String> countryCodes = new HashMap<String, String>() {{
        put("India", "+91");
        put("United States", "+1");
        put("United Kingdom", "+44");
        put("United Arab Emirates", "+971");
        put("Singapore", "+65");
        put("Australia", "+61");
        put("Canada", "+1");
    }};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        usersReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference().child("users");

        initializeViews();
        setupCountrySelector();
        setupListeners();
    }

    private void initializeViews() {
        nameEditText = findViewById(R.id.nameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        countryAutoComplete = findViewById(R.id.countryAutoComplete);
        countryCodeEditText = findViewById(R.id.countryCodeEditText);
        phoneEditText = findViewById(R.id.phoneEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        registerButton = findViewById(R.id.registerButton);
        loginTextView = findViewById(R.id.loginTextView);
    }

    private void setupCountrySelector() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, countries);
        countryAutoComplete.setAdapter(adapter);

        countryAutoComplete.setOnItemClickListener((parent, view, position, id) -> {
            String selectedCountry = (String) parent.getItemAtPosition(position);
            String code = countryCodes.get(selectedCountry);
            if (code != null) {
                countryCodeEditText.setText(code);
            }
        });
        
        // Default to India
        countryAutoComplete.setText("India", false);
        countryCodeEditText.setText("+91");
    }

    private void setupListeners() {
        registerButton.setOnClickListener(v -> initiateRegistration());
        
        loginTextView.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void initiateRegistration() {
        if (!validateInputs()) return;

        setLoadingState(true);

        String email = emailEditText.getText().toString().trim();
        String fullPhone = countryCodeEditText.getText().toString().trim() + phoneEditText.getText().toString().trim();
        
        // Step 1: Check for duplicate Email
        checkDuplicateEmail(email, fullPhone);
    }

    private void checkDuplicateEmail(String email, String fullPhone) {
        usersReference.orderByChild("emailLowercase").equalTo(email.toLowerCase())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            showError("This email is already registered. Please login.");
                        } else {
                            // Step 2: Check for duplicate Phone
                            checkDuplicatePhone(fullPhone);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        showError("Database error: " + error.getMessage());
                    }
                });
    }

    private void checkDuplicatePhone(String fullPhone) {
        String normalizedPhone = fullPhone.replaceAll("[\\\\+\\\\-\\\\s]", "");
        usersReference.orderByChild("phoneNumberNormalized").equalTo(normalizedPhone)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            showError("This mobile number is already registered. Please login.");
                        } else {
                            // Step 3: Send OTP
                            sendVerificationCode(fullPhone);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        showError("Database error: " + error.getMessage());
                    }
                });
    }

    private void sendVerificationCode(String phoneNumber) {
        Log.d(TAG, "Sending OTP to: " + phoneNumber);
        
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull com.google.firebase.auth.PhoneAuthCredential credential) {
                        // This might happen automatically in some cases (instant verification)
                        // But we will handle it in the next screen too
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        Log.e(TAG, "Phone verification failed", e);
                        showError("Failed to send OTP: " + e.getMessage());
                    }

                    @Override
                    public void onCodeSent(@NonNull String verificationId, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        Log.d(TAG, "OTP sent successfully. ID: " + verificationId);
                        
                        // Navigate to OTP Screen
                        Intent intent = new Intent(RegisterActivity.this, OtpVerificationActivity.class);
                        intent.putExtra("fullName", nameEditText.getText().toString().trim());
                        intent.putExtra("email", emailEditText.getText().toString().trim());
                        intent.putExtra("country", countryAutoComplete.getText().toString().trim());
                        intent.putExtra("countryCode", countryCodeEditText.getText().toString().trim());
                        intent.putExtra("phoneNumber", phoneEditText.getText().toString().trim());
                        intent.putExtra("fullPhoneNumber", phoneNumber);
                        intent.putExtra("password", passwordEditText.getText().toString().trim());
                        intent.putExtra("verificationId", verificationId);
                        intent.putExtra("resendToken", token);
                        
                        startActivity(intent);
                        setLoadingState(false);
                    }
                })
                .build();
        
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private boolean validateInputs() {
        String fullName = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String country = countryAutoComplete.getText().toString().trim();
        String phone = phoneEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        String confirmPassword = confirmPasswordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            nameEditText.setError("Full Name is required");
            return false;
        }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Valid Email is required");
            return false;
        }
        if (TextUtils.isEmpty(country)) {
            countryAutoComplete.setError("Please select a country");
            return false;
        }
        if (TextUtils.isEmpty(phone) || phone.length() < 7) {
            phoneEditText.setError("Valid mobile number is required");
            return false;
        }
        if (password.length() < 6) {
            passwordEditText.setError("Password must be at least 6 characters");
            return false;
        }
        if (!password.equals(confirmPassword)) {
            confirmPasswordEditText.setError("Passwords do not match");
            return false;
        }
        return true;
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            registerButton.setEnabled(false);
            registerButton.setText("Sending OTP...");
        } else {
            registerButton.setEnabled(true);
            registerButton.setText("Create Account");
        }
    }

    private void showError(String message) {
        setLoadingState(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
