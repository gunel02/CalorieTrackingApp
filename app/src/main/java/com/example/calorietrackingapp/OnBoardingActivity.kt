package com.example.calorietrackingapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.calorietrackingapp.databinding.ActivityOnBoardingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnBoardingBinding
    private var selectedGoalType: String = "Lose"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnBoardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etTargetDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(this, { _, y, m, d ->
                binding.etTargetDate.setText("$d/${m + 1}/$y")
            }, year, month, day)
            datePicker.show()
        }

        binding.btnLose.setOnClickListener { selectGoalType("Lose") }
        binding.btnGain.setOnClickListener { selectGoalType("Gain") }
        binding.btnMaintain.setOnClickListener { selectGoalType("Maintain") }

        binding.btnNext.setOnClickListener {
            saveUserData()
        }

        appendKgSuffix(binding.etCurrentWeight)
        appendKgSuffix(binding.etTargetWeight)
    }

    private fun selectGoalType(goal: String) {
        selectedGoalType = goal

        binding.btnLose.setBackgroundColor(getColor(if (goal == "Lose") R.color.teal_400 else android.R.color.white))
        binding.btnLose.setTextColor(getColor(if (goal == "Lose") android.R.color.white else android.R.color.black))

        binding.btnGain.setBackgroundColor(getColor(if (goal == "Gain") R.color.teal_400 else android.R.color.white))
        binding.btnGain.setTextColor(getColor(if (goal == "Gain") android.R.color.white else android.R.color.black))

        binding.btnMaintain.setBackgroundColor(getColor(if (goal == "Maintain") R.color.teal_400 else android.R.color.white))
        binding.btnMaintain.setTextColor(getColor(if (goal == "Maintain") android.R.color.white else android.R.color.black))
    }

    private fun saveUserData() {
        val currentWeight = binding.etCurrentWeight.text.toString().trim().removeSuffix(" kg")
        val targetWeight = binding.etTargetWeight.text.toString().trim().removeSuffix(" kg")
        val targetDate = binding.etTargetDate.text.toString().trim()

        if (currentWeight.isEmpty() || targetWeight.isEmpty() || targetDate.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = auth.currentUser?.uid ?: "guest_${System.currentTimeMillis()}"

        val userData = hashMapOf(
            "currentWeight" to currentWeight,
            "targetWeight" to targetWeight,
            "targetDate" to targetDate,
            "goalType" to selectedGoalType
        )

        db.collection("users").document(userId)
            .set(userData)
            .addOnSuccessListener {
                Toast.makeText(this, "Onboarding saved!", Toast.LENGTH_SHORT).show()
                // TODO: Navigate to DashboardActivity
                 startActivity(Intent(this, DashboardActivity::class.java))
                 finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun appendKgSuffix(editText: EditText) {
        editText.addTextChangedListener(object : TextWatcher {
            private var isEditing = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isEditing) return
                isEditing = true

                val text = s.toString().removeSuffix(" kg")
                if (text.isNotEmpty()) {
                    editText.setText("$text kg")
                    editText.setSelection(editText.text!!.length - 3)
                }

                isEditing = false
            }
        })
    }
}
