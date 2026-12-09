from django.contrib import admin
from django.urls import path, include
from homepage.views import article_image

urlpatterns = [
    path('media/<str:name>', article_image, name='article_image'),
    path('admin/', admin.site.urls),
    path('', include('homepage.urls')),
    path('accounts/', include('account.urls')),
]
