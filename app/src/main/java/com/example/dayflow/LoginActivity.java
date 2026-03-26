package com.example.dayflow;

import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.ContentLoadingProgressBar;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private static final int RC_SIGN_IN = 9001;
    private ContentLoadingProgressBar progressBar;
    private static final String TAG = "LoginActivity_Auth";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        progressBar = findViewById(R.id.loginProgress);

        // STABLE GOOGLE SIGN-IN CONFIG
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        setupClickListeners();
    }

    private void setupClickListeners() {
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnGoogle = findViewById(R.id.btnGoogle);
        TextView tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> {
            String email = ((EditText)findViewById(R.id.etEmail)).getText().toString().trim();
            String pass = ((EditText)findViewById(R.id.etPassword)).getText().toString().trim();

            if(email.isEmpty() || pass.isEmpty()) {
                showErrorSnackbar(v, "Please fill all fields");
            } else {
                loginUser(email, pass);
            }
        });

        btnGoogle.setOnClickListener(v -> {
            showLoading(true);
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });

        tvRegister.setOnClickListener(v -> {
            // Future Registration Logic
            showErrorSnackbar(v, "Registration feature coming soon!");
        });
    }

    private void loginUser(String email, String password) {
        showLoading(true);
        mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                sendUserToMain();
            } else {
                showLoading(false);
                showErrorSnackbar(findViewById(android.R.id.content), "Login failed: " + task.getException().getMessage());
            }
        });
    }

    private void sendUserToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        
        // Smooth Activity Transition
        Bundle bundle = ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out).toBundle();
        startActivity(intent, bundle);
        finish();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            handleGoogleSignInResult(task);
        }
    }

    private void handleGoogleSignInResult(Task<GoogleSignInAccount> completedTask) {
        try {
            GoogleSignInAccount account = completedTask.getResult(ApiException.class);
            if (account != null) {
                firebaseAuthWithGoogle(account.getIdToken());
            }
        } catch (ApiException e) {
            showLoading(false);
            int statusCode = e.getStatusCode();
            Log.e(TAG, "Google Sign-In Error Code: " + statusCode);
            
            String message = "Google Login Failed (Code: " + statusCode + ")";
            if (statusCode == 10 || statusCode == 12500) {
                message = "Configuration Error: Check if SHA-1 is in Firebase Console.";
            } else if (statusCode == 7) {
                message = "Network Error: Please check your connection.";
            }
            
            showErrorSnackbar(findViewById(android.R.id.content), message);
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                sendUserToMain();
            } else {
                showLoading(false);
                String error = task.getException() != null ? task.getException().getMessage() : "Unknown Auth Error";
                showErrorSnackbar(findViewById(android.R.id.content), error);
            }
        });
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.show();
            progressBar.setAlpha(0f);
            progressBar.animate().alpha(1f).setDuration(300).start();
        } else {
            progressBar.hide();
        }
    }

    private void showErrorSnackbar(View view, String message) {
        Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);
        snackbar.setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark));
        snackbar.setTextColor(getResources().getColor(android.R.color.white));
        snackbar.show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mAuth.getCurrentUser() != null) {
            sendUserToMain();
        }
    }
}
