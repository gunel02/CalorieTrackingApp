package com.example.calorietrackingapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.calorietrackingapp.databinding.ActivityDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var adapter: MealAdapter
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var dailyGoal = 2000
    private var totalCalories = 0
    private var todayMeals = mutableListOf<Meal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = MealAdapter(mutableListOf()) { meal ->
            deleteMeal(meal)
        }
        binding.rvMeals.layoutManager = LinearLayoutManager(this)
        binding.rvMeals.adapter = adapter

        binding.btnAddMeal.setOnClickListener { addMeal() }

        loadMeals()
    }

    private fun addMeal() {
        val name = binding.etFoodName.text.toString().trim()
        val grams = binding.etWeight.text.toString().trim()
        val calories = binding.etCalories.text.toString().trim()

        if (name.isEmpty() || grams.isEmpty()) {
            Toast.makeText(this, "Enter food name & weight", Toast.LENGTH_SHORT).show()
            return
        }

        val calValue = if (calories.isNotEmpty()) calories.toInt() else (grams.toInt() * 2) // simple est.
        val meal = Meal(
            id = UUID.randomUUID().toString(),
            name = name,
            grams = grams.toInt(),
            calories = calValue,
            time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        )

        val userId = auth.currentUser?.uid ?: "guest"

        db.collection("users")
            .document(userId)
            .collection("meals")
            .document(meal.id)
            .set(meal)
            .addOnSuccessListener {
                Toast.makeText(this, "Meal added", Toast.LENGTH_SHORT).show()
                clearInputs()
                loadMeals()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error adding meal", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadMeals() {
        val userId = auth.currentUser?.uid ?: "guest"
        db.collection("users").document(userId).collection("meals")
            .get()
            .addOnSuccessListener { snapshot ->
                todayMeals.clear()
                totalCalories = 0

                for (doc in snapshot) {
                    val meal = doc.toObject(Meal::class.java)
                    todayMeals.add(meal)
                    totalCalories += meal.calories
                }

                adapter.updateList(todayMeals)

                binding.tvEmptyState.visibility = if (todayMeals.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE

                updateSummary()
            }
    }

    private fun deleteMeal(meal: Meal) {
        val userId = auth.currentUser?.uid ?: "guest"
        db.collection("users").document(userId)
            .collection("meals")
            .document(meal.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Meal deleted", Toast.LENGTH_SHORT).show()
                loadMeals()
            }
    }

    private fun updateSummary() {
        binding.progressCalories.max = dailyGoal
        binding.progressCalories.setProgress(totalCalories, true)
        binding.tvCalories.text = totalCalories.toString()
        val remaining = dailyGoal - totalCalories
        binding.tvRemaining.text = "$remaining calories remaining"

        binding.tvFeedback.text = when {
            remaining > 500 -> "You’re on track! 😌"
            remaining in 1..500 -> "Almost there, be careful! ⚠️"
            else -> "You’ve exceeded your goal 🚨"
        }
    }

    private fun clearInputs() {
        binding.etFoodName.text?.clear()
        binding.etWeight.text?.clear()
        binding.etCalories.text?.clear()
    }
}
