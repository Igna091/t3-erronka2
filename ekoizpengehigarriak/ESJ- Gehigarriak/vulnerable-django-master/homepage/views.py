from pathlib import Path

from django.core.files.storage import default_storage
from django.shortcuts import render, redirect
from django.http import FileResponse, Http404
from .models import Article
from django.db.models import Q
from django.contrib.auth.decorators import login_required
from . import forms
from django.views.decorators.http import require_http_methods, require_safe



# Create your views here.

def indexHome(request):
    articles = Article.objects.all().order_by('date')
    context = {
        'articles': articles
    }
    return render(request, 'homepage/index.html', context)

@require_safe
def article_details(request, slug):
    article = Article.objects.filter(slug=slug).order_by('pk').first()
    if article is None:
        raise Http404
    context = {
        'article': article
    }
    return render(request, 'homepage/post.html', context)

def about(request):
    return render(request, 'homepage/about.html')

@login_required
@require_http_methods(["GET", "POST"])
def share_article(request):
    if request.method == 'POST':
        form = forms.CreateArticle(request.POST, request.FILES)
        if form.is_valid():
            #save article to db
            instance = form.save(commit=False)
            instance.author = request.user
            instance.save()
            return redirect('articles:home')
    else:
        form = forms.CreateArticle()
    context = {
        'form':form,
    }
    return render(request, 'homepage/share.html', context)

@require_http_methods(["GET", "POST"])
def search_articles(request):
    query = (request.POST if request.method == 'POST' else request.GET).get('query', '')
    query = query.strip()[:200]
    results = Article.objects.order_by('date', 'pk')
    if query:
        results = results.filter(Q(title__icontains=query) | Q(body__icontains=query))
    response = render(request, 'homepage/search.html', {'results': results})
    if 'search_cookie' in request.COOKIES:
        response.delete_cookie('search_cookie')
    return response


@require_safe
def article_image(request, name):
    content_types = {
        '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.png': 'image/png',
        '.gif': 'image/gif', '.webp': 'image/webp',
    }
    content_type = content_types.get(Path(name).suffix.lower())
    if not content_type or not Article.objects.filter(thumb=name).exists():
        raise Http404
    try:
        image = default_storage.open(name, 'rb')
    except (FileNotFoundError, OSError) as error:
        raise Http404 from error
    return FileResponse(image, content_type=content_type)
