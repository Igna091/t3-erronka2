from django.contrib import admin

from .forms import CreateArticle
from .models import Article


class AdminArticleForm(CreateArticle):
    class Meta(CreateArticle.Meta):
        fields = [*CreateArticle.Meta.fields, 'author']


@admin.register(Article)
class ArticleAdmin(admin.ModelAdmin):
    form = AdminArticleForm
