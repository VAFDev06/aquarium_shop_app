package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminBlogItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminBlogViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _blogs = MutableLiveData<List<AdminBlogItem>>()
    val blogs: LiveData<List<AdminBlogItem>> get() = _blogs

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> get() = _actionMessage

    fun loadBlogs() {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.getAllBlogs()
            _isLoading.value = false
            result.onSuccess { list ->
                _blogs.value = list
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to load blogs"
            }
        }
    }

    fun saveBlog(
        id: Int?,
        title: String,
        description: String?,
        content: String?,
        status: Int,
        author: String?,
        image: String? = null,
        newImageFile: java.io.File? = null
    ) {
        _isLoading.value = true
        viewModelScope.launch {
            var finalImageUrl = image
            if (newImageFile != null) {
                val uploadResult = repository.uploadBlogImage(newImageFile)
                uploadResult.onSuccess { uploadedUrl ->
                    finalImageUrl = uploadedUrl
                }.onFailure { err ->
                    _isLoading.value = false
                    _actionMessage.value = "Image upload failed: ${err.message}"
                    return@launch
                }
            }
            val result = repository.saveBlog(id, title, description, content, status, author, finalImageUrl)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = if (id != null && id > 0) "Blog updated successfully" else "Blog published successfully"
                loadBlogs()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to save blog"
            }
        }
    }

    fun deleteBlog(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.deleteBlog(id)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Blog deleted successfully"
                loadBlogs()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to delete blog"
            }
        }
    }

    fun togglePublish(blog: AdminBlogItem) {
        val newStatus = if (blog.status == 1) 0 else 1
        saveBlog(blog.id, blog.title, blog.description, blog.content, newStatus, blog.author, blog.image)
    }
}

class AdminBlogViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminBlogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminBlogViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
