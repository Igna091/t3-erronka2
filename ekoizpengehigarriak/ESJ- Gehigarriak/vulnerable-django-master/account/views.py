from django.shortcuts import render, redirect
from django.contrib.auth.forms import UserCreationForm, AuthenticationForm
from django.contrib.auth import login, logout

from django.utils.http import url_has_allowed_host_and_scheme
from django.views.decorators.http import require_http_methods, require_POST

@require_http_methods(["GET", "POST"])
def signup_view(request):
    error = False
    if request.method == 'POST':
        form = UserCreationForm(request.POST)
        if form.is_valid():
            user = form.save()
            # log the user in
            login(request, user)
            return redirect('articles:home')
        else:
            error = True
    else:
        form = UserCreationForm()
    context = {
        'form': form,
        'error': error,
    }
    return render(request, 'account/signup.html', context)

@require_http_methods(["GET", "POST"])
def login_view(request):
    error = False
    if request.method == 'POST':
        form = AuthenticationForm(data = request.POST)
        if form.is_valid():
            #login the user
            user = form.get_user()
            login(request, user)
            target = request.POST.get('next')
            if url_has_allowed_host_and_scheme(target, {request.get_host()}, require_https=request.is_secure()):
                return redirect(target)
            return redirect('articles:home')
        else:
            error = True
    else:
        form = AuthenticationForm()
    context = {
        'form': form,
        'error': error,
    }
    return render(request, 'account/login.html', context)

@require_POST
def logout_view(request):
    logout(request)
    return redirect('articles:home')
