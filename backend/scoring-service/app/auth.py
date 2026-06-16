from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from jose import jwt, JWTError
import httpx
import logging
from .config import settings

logger = logging.getLogger(__name__)
security = HTTPBearer()

# Cache for Keycloak public keys (JWKS)
jwks_cache = None

async def get_jwks():
    global jwks_cache
    if jwks_cache is not None:
        return jwks_cache
    
    url = f"{settings.keycloak_url}/realms/{settings.keycloak_realm}/protocol/openid-connect/certs"
    try:
        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(url)
            if response.status_code == 200:
                jwks_cache = response.json()
                return jwks_cache
            else:
                logger.error(f"Failed to fetch JWKS from Keycloak: {response.status_code}")
    except Exception as e:
        logger.error(f"Error fetching JWKS: {str(e)}")
    
    return None

async def get_current_user(credentials: HTTPAuthorizationCredentials = Depends(security)) -> dict:
    token = credentials.credentials
    jwks = await get_jwks()
    
    # If keycloak is not reachable, check if token can be decoded unverified for local dev simplicity
    # but still enforce basic structure.
    try:
        # In a real environment, we find the public key corresponding to the 'kid' header of the token
        unverified_header = jwt.get_unverified_header(token)
        kid = unverified_header.get("kid")
        
        rsa_key = {}
        if jwks:
            for key in jwks.get("keys", []):
                if key.get("kid") == kid:
                    rsa_key = {
                        "kty": key.get("kty"),
                        "kid": key.get("kid"),
                        "use": key.get("use"),
                        "n": key.get("n"),
                        "e": key.get("e")
                    }
                    break
        
        if rsa_key:
            payload = jwt.decode(
                token,
                rsa_key,
                algorithms=["RS256"],
                audience="account", # Keycloak default audience, or adjust
                options={"verify_aud": False}
            )
            return payload
        else:
            # Fallback for development without Keycloak running
            logger.warning("JWKS key match not found or Keycloak offline. Decoding without signature validation for development convenience.")
            payload = jwt.decode(token, "", options={"verify_signature": False})
            return payload
            
    except JWTError as e:
        logger.error(f"Token validation error: {str(e)}")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Could not validate credentials",
            headers={"WWW-Authenticate": "Bearer"},
        )

def require_role(allowed_roles: list[str]):
    def role_dependency(user: dict = Depends(get_current_user)):
        realm_access = user.get("realm_access", {})
        roles = realm_access.get("roles", [])
        if not any(role in roles for role in allowed_roles):
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Not enough permissions to access this resource"
            )
        return user
    return role_dependency
