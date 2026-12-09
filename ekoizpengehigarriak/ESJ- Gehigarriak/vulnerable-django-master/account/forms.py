from django import forms
from django.contrib.auth.forms import AuthenticationForm


class LoginForm(AuthenticationForm):
    next = forms.CharField(required=False, widget=forms.HiddenInput)
